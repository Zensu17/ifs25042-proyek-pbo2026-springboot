import { UserConfigFn } from 'vite';
import { overrideVaadinConfig } from './vite.generated';

const customConfig: UserConfigFn = (env) => ({
  // Add custom Vite configuration here if needed
});

export default overrideVaadinConfig(customConfig);

