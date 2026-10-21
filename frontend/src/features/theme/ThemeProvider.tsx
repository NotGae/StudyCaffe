import { useLayoutEffect, useState, type ReactNode } from "react";
import { readTheme, ThemeContext } from "./context";
export function ThemeProvider({ children }: { children: ReactNode }) {
  const [theme, setTheme] = useState(readTheme);
  useLayoutEffect(() => {
    document.documentElement.dataset.bsTheme = theme;
    document.documentElement.style.colorScheme = theme;
    try {
      localStorage.setItem("notgae.theme", theme);
    } catch {
      /* The current tab still changes theme. */
    }
  }, [theme]);
  return (
    <ThemeContext
      value={{
        theme,
        toggleTheme: () => setTheme((t) => (t === "light" ? "dark" : "light")),
      }}
    >
      {children}
    </ThemeContext>
  );
}
