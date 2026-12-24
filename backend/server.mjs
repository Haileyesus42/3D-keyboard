import http from 'node:http';
import { createHash } from 'node:crypto';
import { readFileSync, statSync } from 'node:fs';
import path from 'node:path';
import { Readable } from 'node:stream';
import { fileURLToPath } from 'node:url';

const PORT = Number(process.env.PORT || 8787);
const API_KEY = process.env.OPENAI_API_KEY;
const PROVIDER_BASE = (process.env.OPENAI_BASE_URL || 'https://api.openai.com/v1').replace(/\/+$/, '');
const SPEECH_MODEL = process.env.SPEECH_MODEL || 'whisper-1';
const RATE_LIMIT = Number(process.env.RATE_LIMIT_PER_MINUTE || 30);
const MAX_AUDIO = Number(process.env.MAX_AUDIO_BYTES || 12 * 1024 * 1024);
// Sticker packs the keyboard downloads in the background. Publishing a sticker
// is: copy the file into this folder and add a line to its catalog.tsv.
const STICKERS_DIR = path.resolve(
  process.env.STICKERS_DIR || path.join(path.dirname(fileURLToPath(import.meta.url)), 'stickers'),
);
const STICKER_RATE_LIMIT = Number(process.env.STICKER_RATE_LIMIT_PER_MINUTE || 600);
const MAX_STICKER = Number(process.env.MAX_STICKER_BYTES || 1024 * 1024);
const STICKER_FILE = /^[A-Za-z0-9][A-Za-z0-9._-]{0,95}\.(webp|png)$/;

if (!API_KEY) {
  // The key must only ever be set on the server. Without it the server still
  // serves sticker updates; voice answers 503.
  console.warn('OPENAI_API_KEY is not set: voice is disabled, stickers still work.');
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

function requireProvider() {
  if (!API_KEY) throw new HttpError(503, 'Voice is not configured on this server');
}

async function transcribe(req) {
  requireProvider();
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

function sha256(bytes) {
  return createHash('sha256').update(bytes).digest('hex');
}

let stickerCache = null;

/**
 * Reads catalog.tsv (the app's bundled catalog columns: file, Amharic name,
 * English name, holiday set, comma-separated keywords) and hashes every listed
 * file. The result is reused until the catalog or a listed file changes.
 */
function stickerCatalog() {
  const catalogPath = path.join(STICKERS_DIR, 'catalog.tsv');
  let catalogStat;
  try {
    catalogStat = statSync(catalogPath);
  } catch {
    throw new HttpError(404, 'No sticker catalog on this server');
  }

  const rows = [];
  const seen = new Set();
  for (const line of readFileSync(catalogPath, 'utf8').split(/\r?\n/)) {
    if (!line.trim() || line.startsWith('#')) continue;
    const [file = '', nameAm = '', nameEn = '', group = '', keywords = ''] = line
      .split('\t')
      .map((column) => column.trim());
    if (!STICKER_FILE.test(file) || seen.has(file)) {
      console.warn(`Skipping sticker catalog line: ${line.slice(0, 80)}`);
      continue;
    }
    let fileStat;
    try {
      fileStat = statSync(path.join(STICKERS_DIR, file));
    } catch {
      console.warn(`Skipping sticker without a file: ${file}`);
      continue;
    }
    if (!fileStat.isFile() || fileStat.size === 0 || fileStat.size > MAX_STICKER) {
      console.warn(`Skipping sticker with a bad size: ${file}`);
      continue;
    }
    seen.add(file);
    rows.push({ file, nameAm, nameEn, group, keywords, fileStat });
  }

  const key = [
    `${catalogStat.mtimeMs}:${catalogStat.size}`,
    ...rows.map((row) => `${row.file}:${row.fileStat.mtimeMs}:${row.fileStat.size}`),
  ].join('|');
  if (stickerCache?.key === key) return stickerCache;

  const files = new Map();
  const stickers = rows.map((row) => {
    const bytes = readFileSync(path.join(STICKERS_DIR, row.file));
    const hash = sha256(bytes);
    files.set(row.file, {
      bytes,
      sha256: hash,
      type: row.file.endsWith('.png') ? 'image/png' : 'image/webp',
    });
    return {
      file: row.file,
      nameAm: row.nameAm,
      nameEn: row.nameEn,
      group: row.group,
      keywords: row.keywords
        .split(',')
        .map((keyword) => keyword.trim())
        .filter(Boolean),
      size: bytes.length,
      sha256: hash,
      url: `/v1/stickers/files/${row.file}`,
    };
  });
  const version = sha256(JSON.stringify(stickers)).slice(0, 32);
  stickerCache = {
    key,
    etag: `"${version}"`,
    body: JSON.stringify({ version, stickers }),
    files,
  };
  return stickerCache;
}

function isNotModified(req, etag) {
  const header = req.headers['if-none-match'];
  return typeof header === 'string' && header.split(',').some((value) => value.trim() === etag);
}

function sendStickerManifest(req, res) {
  const catalog = stickerCatalog();
  // no-cache: clients revalidate every time, which costs one 304 when nothing changed.
  const headers = { etag: catalog.etag, 'cache-control': 'no-cache' };
  if (isNotModified(req, catalog.etag)) {
    res.writeHead(304, headers);
    res.end();
    return;
  }
  res.writeHead(200, {
    ...headers,
    'content-type': 'application/json; charset=utf-8',
    'content-length': Buffer.byteLength(catalog.body),
  });
  res.end(catalog.body);
}

function sendStickerFile(req, res, name) {
  // Only files listed in the catalog are served, so no path can escape the folder.
  const entry = STICKER_FILE.test(name) ? stickerCatalog().files.get(name) : undefined;
  if (!entry) throw new HttpError(404, 'Not found');
  const etag = `"${entry.sha256}"`;
  const headers = { etag, 'cache-control': 'public, max-age=86400' };
  if (isNotModified(req, etag)) {
    res.writeHead(304, headers);
    res.end();
    return;
  }
  res.writeHead(200, { ...headers, 'content-type': entry.type, 'content-length': entry.bytes.length });
  res.end(entry.bytes);
}

const providerWindows = new Map();
const stickerWindows = new Map();

function allowRequest(windows, ip, limit) {
  const now = Date.now();
  const windowStart = now - 60_000;
  const entries = (windows.get(ip) || []).filter((time) => time > windowStart);
  if (entries.length >= limit) {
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
    const pathname = new URL(req.url || '/', 'http://localhost').pathname;
    if (req.method === 'GET' && pathname === '/health') {
      json(res, 200, { ok: true });
      return;
    }
    if (req.method === 'GET' && pathname.startsWith('/v1/stickers/')) {
      if (!allowRequest(stickerWindows, ip, STICKER_RATE_LIMIT)) {
        throw new HttpError(429, 'Too many requests');
      }
      if (pathname === '/v1/stickers/manifest') {
        sendStickerManifest(req, res);
        return;
      }
      if (pathname.startsWith('/v1/stickers/files/')) {
        sendStickerFile(req, res, pathname.slice('/v1/stickers/files/'.length));
        return;
      }
      throw new HttpError(404, 'Not found');
    }
    if (!allowRequest(providerWindows, ip, RATE_LIMIT)) throw new HttpError(429, 'Too many requests');
    if (req.method === 'POST' && pathname === '/v1/voice/transcribe') {
      json(res, 200, await transcribe(req));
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
