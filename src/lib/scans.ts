import * as FileSystem from 'expo-file-system/legacy';
import * as Print from 'expo-print';

export type ScanPage = {
  id: string;
  uri: string;
  text: string;
  createdAt: number;
  width: number;
  height: number;
};

const INDEX_FILE = 'index.json';

function scanDirectory(): string {
  if (!FileSystem.documentDirectory) throw new Error('App storage is unavailable');
  return `${FileSystem.documentDirectory}scans/`;
}

function indexPath(): string {
  return `${scanDirectory()}${INDEX_FILE}`;
}

async function ensureDirectory() {
  await FileSystem.makeDirectoryAsync(scanDirectory(), { intermediates: true });
}

export async function loadScans(): Promise<ScanPage[]> {
  try {
    const info = await FileSystem.getInfoAsync(indexPath());
    if (!info.exists) return [];
    const raw = await FileSystem.readAsStringAsync(indexPath());
    const parsed: unknown = JSON.parse(raw);
    if (!Array.isArray(parsed)) return [];
    return parsed.filter((item): item is ScanPage => {
      if (typeof item !== 'object' || item === null) return false;
      const candidate = item as Partial<ScanPage>;
      return (
        typeof candidate.id === 'string' &&
        typeof candidate.uri === 'string' &&
        typeof candidate.text === 'string' &&
        typeof candidate.createdAt === 'number'
      );
    });
  } catch {
    return [];
  }
}

export async function saveScans(pages: ScanPage[]): Promise<void> {
  await ensureDirectory();
  await FileSystem.writeAsStringAsync(indexPath(), JSON.stringify(pages));
}

export async function addScanPage(
  sourceUri: string,
  width: number,
  height: number,
): Promise<ScanPage> {
  await ensureDirectory();
  const id = `page-${Date.now()}-${Math.floor(Math.random() * 1_000_000)}`;
  const target = `${scanDirectory()}${id}.jpg`;
  await FileSystem.copyAsync({ from: sourceUri, to: target });
  const page: ScanPage = {
    id,
    uri: target,
    text: '',
    createdAt: Date.now(),
    width,
    height,
  };
  const pages = await loadScans();
  await saveScans([...pages, page]);
  return page;
}

export async function deleteScanPage(page: ScanPage): Promise<void> {
  try {
    await FileSystem.deleteAsync(page.uri, { idempotent: true });
  } catch {
    // The index entry is still removed by the caller.
  }
}

export async function createScanPdf(pages: ScanPage[]): Promise<string> {
  if (pages.length === 0) throw new Error('No pages to export');
  const images: string[] = [];
  for (const page of pages) {
    const base64 = await FileSystem.readAsStringAsync(page.uri, { encoding: 'base64' });
    images.push(
      `<div style="page-break-after: always; page-break-inside: avoid;">` +
        `<img src="data:image/jpeg;base64,${base64}" style="display:block; width:100%; height:auto;" />` +
        `</div>`,
    );
  }
  const html = `<!doctype html>
<html>
<head>
<meta charset="utf-8" />
<style>
  @page { margin: 18px; }
  body { margin: 0; padding: 0; background: #ffffff; }
  img { display: block; width: 100%; height: auto; }
</style>
</head>
<body>${images.join('')}</body>
</html>`;
  const result = await Print.printToFileAsync({ html });
  return result.uri;
}
