import type { NextConfig } from "next";
import path from "node:path";

const nextConfig: NextConfig = {
  reactStrictMode: true,
  // Nenhum segredo de servidor é exposto ao navegador. Variáveis públicas
  // são prefixadas com NEXT_PUBLIC_ e nunca contêm credenciais.
  poweredByHeader: false,
  turbopack: {
    root: path.resolve(process.cwd()),
  },
};

export default nextConfig;
