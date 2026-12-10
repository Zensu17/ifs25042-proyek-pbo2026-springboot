import { Plugin, UserConfigFn } from 'vite';
import { overrideVaadinConfig } from './vite.generated';

const CRITICAL_CHUNK_RE = /^VAADIN\/build\/(generated-flow-imports|FlowClient|FlowBootstrap)-.+\.js$/;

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
  plugins: [preloadCriticalChunksPlugin()],
});

export default overrideVaadinConfig(customConfig);
