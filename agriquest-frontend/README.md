# AgriQuest frontend

Run `npm ci` and `npm run dev` in this directory. The development API defaults to localhost port 8080. For a same-origin deployment set `VITE_API_URL=/api` before building and proxy that path to Spring Boot. Keep Groq credentials on the server. Run `node --test`, `npm run lint` and `npm run build` here.

The floating assistant takes a page snapshot when a question is sent. Students can expand the chat, accept a visual guide, request hints or preview a single page or farm image before sharing it. See the [engineering review and manual checks](../ENGINEERING_REVIEW.md).

## Optional farm assets

Place local GLB files in `public/assets/farm/`:

- `farmhouse.glb`
- `tractor.glb`
- `farmer.glb`

Enable them for the farm scene with the Vite environment variable:

```text
VITE_ENABLE_FARM_ASSETS=true
```

The procedural farmhouse and tractor remain the automatic fallback when the flag is disabled or an asset cannot load.

Currently, two official plugins are available:

- [@vitejs/plugin-react](https://github.com/vitejs/vite-plugin-react/blob/main/packages/plugin-react) uses [Oxc](https://oxc.rs)
- [@vitejs/plugin-react-swc](https://github.com/vitejs/vite-plugin-react/blob/main/packages/plugin-react-swc) uses [SWC](https://swc.rs/)

## React Compiler

The React Compiler is not enabled on this template because of its impact on dev & build performances. To add it, see [this documentation](https://react.dev/learn/react-compiler/installation).

## Expanding the Oxlint configuration

If you are developing a production application, we recommend using TypeScript with type-aware lint rules enabled. Check out the [TS template](https://github.com/vitejs/vite/tree/main/packages/create-vite/template-react-ts) for information on how to integrate TypeScript and Oxlint's TypeScript related rules in your project.
