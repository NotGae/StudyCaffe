export const paths = {
  home: "/",
  login: "/login",
  privacy: "/privacy",
  terms: "/terms",
} as const;
export const navigation = [{ label: "홈", href: paths.home }] as const;
export const LEGAL_INFO = {
  serviceName: "StudyCaffe",
  domain: "https://studycaffe.site",
  supportEmail: "gwwsuqjn@gmail.com",
  effectiveDate: "2026-12-14",
} as const;

