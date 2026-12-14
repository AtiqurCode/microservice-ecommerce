/** Coerce API payloads to an array so HTML/error bodies never blow up .map/.filter. */
export function asArray<T = unknown>(value: unknown): T[] {
  return Array.isArray(value) ? value as T[] : []
}
