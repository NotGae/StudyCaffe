
export type PageMetadata = {
  number: number;
  totalPages: number;
  totalElements: number;
};

export type PaginatedResponse<T> = {
  content: T[];
  page?: PageMetadata;
} & Partial<PageMetadata>;

export function readPageMetadata<T>(
  response: PaginatedResponse<T>,
  errorMessage: string
): { content: T[] } & PageMetadata {
  const metadata = response.page ?? response;

  if (
    !Array.isArray(response.content) ||
    !Number.isInteger(metadata.number) ||
    !Number.isInteger(metadata.totalPages) ||
    !Number.isInteger(metadata.totalElements)
  ) {
    throw new Error(errorMessage);
  }

  return {
    content: response.content,
    number: metadata.number!,
    totalPages: metadata.totalPages!,
    totalElements: metadata.totalElements!,
  };
}
