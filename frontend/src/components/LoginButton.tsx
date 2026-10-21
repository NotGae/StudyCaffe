import { Link, useRouteLoaderData } from "react-router-dom";
import type { ReactNode } from "react";
import type { AuthStatus } from "../services/auth";
import { paths } from "../config/navigation";
export function LoginButton({
  children = "로그인",
  className = "",
}: {
  children?: ReactNode;
  className?: string;
}) {
  const { authStatus } = useRouteLoaderData("root") as { authStatus: AuthStatus };
  if (authStatus !== "anonymous") return null;

  return (
    <Link to={paths.login} className={`btn btn-primary ${className}`}>
      {children}
    </Link>
  );
}
