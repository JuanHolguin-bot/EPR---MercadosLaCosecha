import { useEffect, useMemo, useState } from 'react';

/** Normaliza texto para búsquedas insensibles a mayúsculas y tildes. */
export function normalizar(texto: string): string {
  return texto
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase();
}

/**
 * Filtro local para tablas pequeñas: recibe las filas y una función que
 * extrae el texto buscable de cada fila.
 */
export function useTableSearch<T>(rows: T[], getText: (row: T) => string) {
  const [query, setQuery] = useState('');

  const filtered = useMemo(() => {
    const q = normalizar(query.trim());
    if (!q) {
      return rows;
    }
    return rows.filter((row) => normalizar(getText(row)).includes(q));
  }, [rows, getText, query]);

  return { query, setQuery, filtered, total: rows.length };
}

/** Retrasa la actualización de un valor (útil para búsquedas server-side). */
export function useDebouncedValue<T>(value: T, delayMs = 250): T {
  const [debounced, setDebounced] = useState(value);

  useEffect(() => {
    const timer = window.setTimeout(() => setDebounced(value), delayMs);
    return () => window.clearTimeout(timer);
  }, [value, delayMs]);

  return debounced;
}
