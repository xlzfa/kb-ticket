/**
 * 把 Vite 构建产物复制到 Spring Boot 的 static 目录，
 * 这样 `mvn package` 出来的 jar 就自带前端页面。
 *
 * 注意：会清空 static 下除 KB-Ticket.md 之外的内容。
 */
import { cp, readdir, rm } from 'node:fs/promises';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const here = path.dirname(fileURLToPath(import.meta.url));
const frontendDir = path.resolve(here, '..');
const distDir = path.join(frontendDir, 'dist');
const staticDir = path.resolve(frontendDir, '..', 'src', 'main', 'resources', 'static');

const entries = await readdir(staticDir, { withFileTypes: true }).catch(() => []);
for (const entry of entries) {
  if (entry.name === 'KB-Ticket.md') continue;
  await rm(path.join(staticDir, entry.name), { recursive: true, force: true });
}

await cp(distDir, staticDir, { recursive: true });
console.log(`已复制 ${distDir} -> ${staticDir}`);
