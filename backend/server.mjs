import http from 'node:http';
import { Readable } from 'node:stream';

const PORT = Number(process.env.PORT || 8787);
const API_KEY = process.env.OPENAI_API_KEY;
const PROVIDER_BASE = (process.env.OPENAI_BASE_URL || 'https://api.openai.com/v1').replace(/\/+$/, '');
const SPEECH_MODEL = process.env.SPEECH_MODEL || 'whisper-1';
const VISION_MODEL = process.env.VISION_MODEL || 'gpt-4o-mini';
const RATE_LIMIT = Number(process.env.RATE_LIMIT_PER_MINUTE || 30);
const MAX_AUDIO = Number(process.env.MAX_AUDIO_BYTES || 12 * 1024 * 1024);
const MAX_IMAGE = Number(process.env.MAX_IMAGE_BYTES || 8 * 1024 * 1024);

if (!API_KEY) {
  console.error('OPENAI_API_KEY is required. It must only be set on the server.');
  process.exit(1);
}

class HttpError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

function json(res, status, body) {
  const payload = JSON.stringify(body);
  res.writeHead(status, {
    'content-type': 'application/json; charset=utf-8',
    'content-length': Buffer.byteLength(payload),
    'cache-control': 'no-store',
  });
  res.end(payload);
}

function providerError(body, status) {
  let message = '';
  try {
    const parsed = JSON.parse(body);
    message = parsed?.error?.message || parsed?.error || '';
  } catch {
    message = body;
  }
  return new HttpError(status, String(message || 'Provider request failed').slice(0, 300));
}

async function readLimited(req, limit) {
  const chunks = [];
  let total = 0;
  for await (const chunk of req) {
    total += chunk.length;
    if (total > limit) throw new HttpError(413, 'Request body is too large');
    chunks.push(chunk);
  }
  return Buffer.concat(chunks);
}

async function readJson(req, limit) {
  const raw = await readLimited(req, limit);
  try {
    return JSON.parse(raw.toString('utf8'));
  } catch {
    throw new HttpError(400, 'Invalid JSON');
  }
}

async function formRequest(req) {
  const request = new Request(`http://localhost${req.url}`, {
    method: 'POST',
    headers: req.headers,
    body: Readable.toWeb(req),
    duplex: 'half',
  });
  try {
    return await request.formData();
  } catch {
    throw new HttpError(400, 'Invalid multipart form');
  }
}

async function transcribe(req) {
  const form = await formRequest(req);
  const file = form.get('file');
  if (!(file instanceof File)) throw new HttpError(400, 'Missing audio file');
  if (file.size > MAX_AUDIO) throw new HttpError(413, 'Audio file is too large');

  const providerForm = new FormData();
  providerForm.append(
    'file',
    new File([await file.arrayBuffer()], file.name || 'voice.m4a', {
      type: file.type || 'audio/mp4',
    }),
  );
  providerForm.append('model', SPEECH_MODEL);
  providerForm.append('response_format', 'json');
  const language = form.get('language');
  if (typeof language === 'string' && language) providerForm.append('language', language);
  const prompt = form.get('prompt');
  if (typeof prompt === 'string' && prompt) providerForm.append('prompt', prompt);

  const response = await fetch(`${PROVIDER_BASE}/audio/transcriptions`, {
    method: 'POST',
    headers: { authorization: `Bearer ${API_KEY}` },
    body: providerForm,
  });
  const text = await response.text();
  if (!response.ok) throw providerError(text, response.status);
  let parsed;
  try {
    parsed = JSON.parse(text);
  } catch {
    throw new HttpError(502, 'Transcription provider returned invalid JSON');
  }
  const transcript = typeof parsed?.text === 'string' ? parsed.text.trim() : '';
  if (!transcript) throw new HttpError(502, 'Transcription provider returned no text');
  return { text: transcript };
}

function contentText(content) {
  if (typeof content === 'string') return content;
  if (!Array.isArray(content)) return '';
  return content
    .map((part) => (typeof part?.text === 'string' ? part.text : ''))
    .join('');
}

async function ocr(req) {
  const body = await readJson(req, MAX_IMAGE * 2);
  const { imageBase64, mimeType } = body ?? {};
  if (typeof imageBase64 !== 'string' || !imageBase64) {
    throw new HttpError(400, 'Missing imageBase64');
  }
  if (typeof mimeType !== 'string' || !mimeType.startsWith('image/')) {
    throw new HttpError(400, 'Invalid mimeType');
  }
  const imageBytes = Buffer.from(imageBase64, 'base64');
  if (imageBytes.length > MAX_IMAGE) throw new HttpError(413, 'Image is too large');

  const response = await fetch(`${PROVIDER_BASE}/chat/completions`, {
    method: 'POST',
    headers: {
      authorization: `Bearer ${API_KEY}`,
      'content-type': 'application/json',
    },
    body: JSON.stringify({
      model: VISION_MODEL,
      messages: [
        {
          role: 'system',
          content:
            'You are a document OCR engine. Transcribe every visible character exactly, ' +
            'preserving line breaks and reading order. Return only the transcribed text, ' +
            'with no commentary, translation or Markdown fences.',
        },
        {
          role: 'user',
          content: [
            { type: 'text', text: 'Extract all text from this document page.' },
            {
              type: 'image_url',
              image_url: { url: `data:${mimeType};base64,${imageBase64}` },
            },
          ],
        },
      ],
    }),
  });
  const text = await response.text();
  if (!response.ok) throw providerError(text, response.status);
  let parsed;
  try {
    parsed = JSON.parse(text);
  } catch {
    throw new HttpError(502, 'OCR provider returned invalid JSON');
  }
  const result = contentText(parsed?.choices?.[0]?.message?.content).trim();
  if (!result) throw new HttpError(502, 'OCR provider returned no text');
  return { text: result };
}

const windows = new Map();

function allowRequest(ip) {
  const now = Date.now();
  const windowStart = now - 60_000;
  const entries = (windows.get(ip) || []).filter((time) => time > windowStart);
  if (entries.length >= RATE_LIMIT) {
    windows.set(ip, entries);
    return false;
  }
  entries.push(now);
  windows.set(ip, entries);
  return true;
}

const server = http.createServer(async (req, res) => {
  try {
    const ip = req.socket.remoteAddress || 'unknown';
    if (req.method === 'GET' && req.url === '/health') {
      json(res, 200, { ok: true });
      return;
    }
    if (!allowRequest(ip)) throw new HttpError(429, 'Too many requests');
    if (req.method === 'POST' && req.url === '/v1/voice/transcribe') {
      json(res, 200, await transcribe(req));
      return;
    }
    if (req.method === 'POST' && req.url === '/v1/ocr') {
      json(res, 200, await ocr(req));
      return;
    }
    throw new HttpError(404, 'Not found');
  } catch (error) {
    const status = error instanceof HttpError ? error.status : 500;
    const message = error instanceof Error ? error.message : 'Unexpected error';
    console.error(`[${status}] ${message}`);
    json(res, status, { error: { message } });
  }
});

server.listen(PORT, () => {
  console.log(`Fidel backend listening on port ${PORT}`);
});
