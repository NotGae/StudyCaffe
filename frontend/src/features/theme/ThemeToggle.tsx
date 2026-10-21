import { useTheme } from "./context";
export function ThemeToggle() {
  const { theme, toggleTheme } = useTheme();
  return (
    <button
      type="button"
      className="btn btn-sm btn-outline-secondary"
      onClick={toggleTheme}
      aria-label={`${theme === "light" ? "다크" : "라이트"} 모드로 전환`}
      title="테마 전환"
    >
      <span aria-hidden="true">{theme === "light" ? "☾" : "☀"}</span>
      <span className="ms-1">{theme === "light" ? "다크" : "라이트"}</span>
    </button>
  );
}
