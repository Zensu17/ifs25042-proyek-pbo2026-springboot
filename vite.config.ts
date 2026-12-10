import fs from 'node:fs';
import path from 'node:path';
import MagicString from 'magic-string';
import { Plugin, UserConfigFn } from 'vite';
import { overrideVaadinConfig } from './vite.generated';

const CRITICAL_CHUNK_RE =
  /^VAADIN\/build\/(generated-flow-imports|FlowClient|FlowBootstrap|ApplicationConnection)-.+\.js$/;

const DASHBOARD_VIRTUAL_ID = 'virtual:crisissim-dashboard-components';
const RESOLVED_DASHBOARD_VIRTUAL_ID = '\0crisissim-dashboard-components.js';

const UNUSED_FLOW_IMPORTS = [
  '@vaadin/tooltip/src/vaadin-tooltip.js',
  '@vaadin/multi-select-combo-box/src/vaadin-multi-select-combo-box.js',
  '@vaadin/grid/src/vaadin-grid-column-group.js',
  '@vaadin/context-menu/src/vaadin-context-menu.js',
  'Frontend/generated/jar-resources/vaadin-context-menu/contextMenuConnector.ts',
  'Frontend/generated/jar-resources/vaadin-context-menu/contextMenuTargetConnector.ts',
] as const;

const DASHBOARD_FLOW_IMPORTS = [
  '@vaadin/app-layout/src/vaadin-app-layout.js',
  '@vaadin/app-layout/src/vaadin-drawer-toggle.js',
  '@vaadin/side-nav/src/vaadin-side-nav.js',
  '@vaadin/side-nav/src/vaadin-side-nav-item.js',
  '@vaadin/avatar/src/vaadin-avatar.js',
  '@vaadin/dialog/src/vaadin-dialog.js',
  '@vaadin/combo-box/src/vaadin-combo-box.js',
  'Frontend/generated/jar-resources/vaadin-combo-box/comboBoxConnector.ts',
  '@vaadin/component-base/src/debounce.js',
  '@vaadin/component-base/src/async.js',
  '@vaadin/combo-box/src/vaadin-combo-box-placeholder.js',
  '@vaadin/combo-box/src/vaadin-combo-box-data-provider-mixin.js',
  '@vaadin/grid/src/vaadin-grid.js',
  '@vaadin/grid/src/vaadin-grid-column.js',
  '@vaadin/grid/src/vaadin-grid-sorter.js',
  '@vaadin/checkbox/src/vaadin-checkbox.js',
  'Frontend/generated/jar-resources/vaadin-grid/gridConnector.ts',
  '@vaadin/component-base/src/dom-utils.js',
  '@vaadin/grid/src/vaadin-grid-active-item-mixin.js',
  'Frontend/generated/jar-resources/vaadin-grid/vaadin-grid-flow-selection-column.ts',
  '@vaadin/grid/src/vaadin-grid-data-provider-mixin.js',
  '@vaadin/grid/src/vaadin-grid-mixin.js',
  'Frontend/generated/jar-resources/lit-renderer.ts',
  'lit/directives/live.js',
  '@vaadin/component-base/src/gestures.js',
  '@vaadin/tabs/src/vaadin-tab.js',
  '@vaadin/tabs/src/vaadin-tabs.js',
  '@vaadin/text-area/src/vaadin-text-area.js',
  '@vaadin/integer-field/src/vaadin-integer-field.js',
  '@vaadin/number-field/src/vaadin-number-field.js',
  '@vaadin/upload/src/vaadin-upload.js',
  'Frontend/generated/jar-resources/vaadin-upload/uploadManagerConnector.ts',
  '@vaadin/upload/vaadin-upload-manager.js',
] as const;

const REMOVED_FROM_MAIN_ENTRY = new Set<string>([
  ...UNUSED_FLOW_IMPORTS,
  ...DASHBOARD_FLOW_IMPORTS,
]);

const DASHBOARD_LAZY_LOADER_JS = `
let _dashboardPromise = null;
const _loadDashboard = () => (_dashboardPromise ||= import('${DASHBOARD_VIRTUAL_ID}'));
const _isAuthPath = () => /^\\/(login|register)\\/?$/.test(window.location.pathname);
if (!_isAuthPath()) {
  await _loadDashboard();
} else {
  const _warmDashboard = () => {
    _loadDashboard();
    window.removeEventListener('focusin', _warmDashboard, true);
    window.removeEventListener('pointerdown', _warmDashboard, true);
    window.removeEventListener('keydown', _warmDashboard, true);
    window.removeEventListener('popstate', _warmDashboard);
  };
  window.addEventListener('focusin', _warmDashboard, { capture: true, passive: true });
  window.addEventListener('pointerdown', _warmDashboard, { capture: true, passive: true });
  window.addEventListener('keydown', _warmDashboard, { capture: true, passive: true });
  window.addEventListener('popstate', _warmDashboard, { passive: true });
}
`;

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

const optimizeFlowImportsPlugin = (): Plugin => ({
  name: 'crisissim-optimize-flow-imports',
  resolveId(source) {
    if (source === DASHBOARD_VIRTUAL_ID) {
      return RESOLVED_DASHBOARD_VIRTUAL_ID;
    }
    return null;
  },
  load(id) {
    if (id === RESOLVED_DASHBOARD_VIRTUAL_ID) {
      return DASHBOARD_FLOW_IMPORTS.map((spec) => `import '${spec}';`).join('\n') + '\n';
    }
    return null;
  },
  transform(code, id) {
    if (!id.replace(/\\/g, '/').endsWith('generated/flow/generated-flow-imports.js')) {
      return null;
    }
    const s = new MagicString(code);
    let changed = false;
    const importRe = /^import\s+['"]([^'"]+)['"];\s*\r?\n?/gm;
    for (const m of code.matchAll(importRe)) {
      if (REMOVED_FROM_MAIN_ENTRY.has(m[1])) {
        const start = m.index ?? 0;
        s.remove(start, start + m[0].length);
        changed = true;
      }
    }
    const pendingReturn = 'return Promise.all(pending);';
    const retIdx = code.indexOf(pendingReturn);
    if (retIdx !== -1) {
      s.overwrite(
        retIdx,
        retIdx + pendingReturn.length,
        'if (!_isAuthPath()) { pending.push(_loadDashboard()); }\n  return Promise.all(pending);'
      );
      changed = true;
    }
    if (!changed) {
      return null;
    }
    s.append(DASHBOARD_LAZY_LOADER_JS);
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
  plugins: [optimizeFlowImportsPlugin(), pruneVaadinIconsetPlugin(), preloadCriticalChunksPlugin()],
});

export default overrideVaadinConfig(customConfig);
