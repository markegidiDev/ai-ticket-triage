import type { Config } from "tailwindcss";

export default {
  content: ["./index.html", "./src/**/*.{ts,tsx}"],
  theme: {
    extend: {
      colors: {
        canvas: "#f4f5f7",
        ink: "#0f172a",
        accent: "#0b8b6e",
        accentDark: "#0a6d57",
        panel: "#ffffff",
        line: "#dbe4ee"
      },
      boxShadow: {
        card: "0 18px 45px rgba(15, 23, 42, 0.08)"
      },
      fontFamily: {
        sans: ["Space Grotesk", "ui-sans-serif", "system-ui"]
      }
    }
  },
  plugins: []
} satisfies Config;
