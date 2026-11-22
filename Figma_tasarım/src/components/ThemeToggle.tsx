import { Moon, Sun } from "lucide-react";
import { useApp } from "../store";
import { IconButton } from "./ui";

export function ThemeToggle() {
  const { theme, toggleTheme } = useApp();
  return (
    <IconButton
      icon={theme === "light" ? Moon : Sun}
      label={
        theme === "light" ? "Kömür Mürekkep (koyu) temaya geç" : "Sıcak Kâğıt (açık) temaya geç"
      }
      onClick={toggleTheme}
    />
  );
}
