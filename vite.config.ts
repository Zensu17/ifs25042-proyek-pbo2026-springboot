import fs from 'node:fs';
import path from 'node:path';
import MagicString from 'magic-string';
import { Plugin, UserConfigFn } from 'vite';
import { overrideVaadinConfig } from './vite.generated';

const CRITICAL_CHUNK_RE =
  /^VAADIN\/build\/(generated-flow-imports|FlowClient|FlowBootstrap|ApplicationConnection|markdown-helpers)-.+\.js$/;

const collectJavaFiles = (dir: string, out: string[]): void => {
  if (!fs.existsSync(dir)) {
    return;
  }
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    const fullPath = path.join(dir, entry.name);
    if (entry.isDirectory()) {
      collectJavaFiles(fullPath, out);
    } else if (entry.isFile() && entry.name.endsWith('.java')) {
      out.push(fullPath);
    }
  }
};

const collectUsedVaadinIcons = (): Set<string> => {
  const used = new Set<string>(['angle-down']);
  const javaFiles: string[] = [];
  collectJavaFiles(path.resolve(process.cwd(), 'src/main/java'), javaFiles);
  const enumRe = /VaadinIcon\.([A-Z0-9_]+)/g;
  const directRe = /vaadin:([a-z0-9-]+)/g;
  for (const file of javaFiles) {
    const src = fs.readFileSync(file, 'utf-8');
    for (const m of src.matchAll(enumRe)) {
      used.add(m[1].toLowerCase().replace(/_/g, '-'));
    }
    for (const m of src.matchAll(directRe)) {
      used.add(m[1]);
    }
  }
  return used;
};

const pruneVaadinIconsetPlugin = (): Plugin => ({
  name: 'crisissim-prune-vaadin-iconset',
  transform(code, id) {
    if (!id.replace(/\\/g, '/').endsWith('@vaadin/icons/vaadin-iconset.js')) {
      return null;
    }
    const needed = collectUsedVaadinIcons();
    const gRe = /<g id="vaadin:([^"]+)">([\s\S]*?)<\/g>\s*/g;
    const useRe = /<use href="#vaadin:([^"]+)"/g;
    const entries: Array<{ name: string; start: number; end: number; deps: string[] }> = [];
    const depsByName = new Map<string, string[]>();

    for (const m of code.matchAll(gRe)) {
      const name = m[1];
      const start = m.index ?? 0;
      const end = start + m[0].length;
      const deps: string[] = [];
      for (const u of m[2].matchAll(useRe)) {
        deps.push(u[1]);
      }
      entries.push({ name, start, end, deps });
      depsByName.set(name, deps);
    }

    if (entries.length === 0) {
      return null;
    }

    const queue = Array.from(needed);
    while (queue.length > 0) {
      const current = queue.pop()!;
      for (const dep of depsByName.get(current) ?? []) {
        if (!needed.has(dep)) {
          needed.add(dep);
          queue.push(dep);
        }
      }
    }

    const s = new MagicString(code);
    for (const entry of entries) {
      if (!needed.has(entry.name)) {
        s.remove(entry.start, entry.end);
      }
    }
    return {
      code: s.toString(),
      map: s.generateMap({ hires: true }),
    };
  },
});

const preloadCriticalChunksPlugin = (): Plugin => ({
  name: 'crisissim-preload-critical-chunks',
  transformIndexHtml: {
    order: 'post',
    handler(html, ctx) {
      if (!ctx.bundle) {
        return html;
      }
      const tags: string[] = [];
      for (const item of Object.values(ctx.bundle)) {
        if (item.type === 'chunk' && CRITICAL_CHUNK_RE.test(item.fileName) && !html.includes(item.fileName)) {
          tags.push(`<link rel="modulepreload" crossorigin href="./${item.fileName}">`);
        }
      }
      if (tags.length === 0) {
        return html;
      }
      return html.replace('</head>', `${tags.join('\n')}\n</head>`);
    },
  },
});

const customConfig: UserConfigFn = () => ({
  build: {
    sourcemap: true,
    rolldownOptions: {
      output: {
        sourcemapExcludeSources: true,
      },
    },
  },
  plugins: [pruneVaadinIconsetPlugin(), preloadCriticalChunksPlugin()],
});

export default overrideVaadinConfig(customConfig);
