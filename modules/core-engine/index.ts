// The JS-facing entry point for the local module. The app imports the typed
// wrapper from src/lib/core.ts, but keeping this file makes the module usable
// on its own from any JS bundle.
export * from '../../src/lib/core';
