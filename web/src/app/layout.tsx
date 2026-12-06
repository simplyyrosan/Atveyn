import type { Metadata } from "next";
import "./globals.css";
import { ThemeProvider } from "@/components/ThemeProvider";
import { Navbar } from "@/components/Navbar";

export const metadata: Metadata = {
  title: "Atveyn Community — Timetable Presets Marketplace",
  description:
    "Browse, preview, and apply reusable college timetable presets straight into the Atveyn Android attendance app. 100% free, offline-first, zero personal data.",
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="en" suppressHydrationWarning>
      <body className="min-h-screen flex flex-col">
        <ThemeProvider>
          <Navbar />
          <main className="flex-1">{children}</main>
          <footer className="border-t border-slate-200 dark:border-rim py-8 text-center text-xs text-slate-500 dark:text-slate-400">
            <div className="max-w-6xl mx-auto px-4 flex flex-col sm:flex-row items-center justify-between gap-3">
              <p>Atveyn Community Timetable Presets &bull; Zero Personal or Attendance Data Shared</p>
              <div className="flex items-center gap-4">
                <a
                  href="https://github.com/simplyyrosan/Atveyn/releases/latest"
                  target="_blank"
                  rel="noreferrer"
                  className="hover:text-brand-light font-medium"
                >
                  Download Android APK
                </a>
                <a
                  href="https://github.com/simplyyrosan/Atveyn"
                  target="_blank"
                  rel="noreferrer"
                  className="hover:text-brand-light font-medium"
                >
                  GitHub
                </a>
              </div>
            </div>
          </footer>
        </ThemeProvider>
      </body>
    </html>
  );
}
