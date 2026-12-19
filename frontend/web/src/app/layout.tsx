import type { Metadata } from "next";
import "./globals.css";
import { DemoProvider } from "@/services/store";
import { SessionProvider } from "@/services/session";

export const metadata: Metadata = {
  title: "FinMEI — Finanças para MEIs e autônomos",
  description:
    "Organize entradas, saídas, salário virtual e reservas. Nome e identidade provisórios.",
};

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return (
    <html lang="pt-BR">
      <body>
        <SessionProvider>
          <DemoProvider>{children}</DemoProvider>
        </SessionProvider>
      </body>
    </html>
  );
}
