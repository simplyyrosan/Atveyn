import type { Config } from "tailwindcss";

const config: Config = {
  darkMode: "class",
  content: [
    "./src/pages/**/*.{js,ts,jsx,tsx,mdx}",
    "./src/components/**/*.{js,ts,jsx,tsx,mdx}",
    "./src/app/**/*.{js,ts,jsx,tsx,mdx}",
  ],
  theme: {
    extend: {
      colors: {
        obsidian: "#08090D",
        surface: "#10121A",
        elevated: "#151722",
        highlight: "#1C1E2B",
        rim: "#262838",
        brand: {
          DEFAULT: "#7059FE",
          light: "#8B5CF6",
          dark: "#5B4AE4",
        },
      },
    },
  },
  plugins: [],
};
export default config;
