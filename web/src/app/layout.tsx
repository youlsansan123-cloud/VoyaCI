import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "VoyaCI — Agence de voyages distribuée",
  description:
    "Plateforme distribuée de réservation aérienne, plans de vol, planification des équipages et supervision temps réel.",
};

export default function RootLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <html lang="fr" suppressHydrationWarning>
      <body className="min-h-screen font-sans">{children}</body>
    </html>
  );
}
