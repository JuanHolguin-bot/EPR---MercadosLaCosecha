import type { ReactNode } from 'react';

interface Props {
  children: ReactNode;
  /** Clase de altura máxima del contenedor. */
  maxHeightClassName?: string;
  className?: string;
  /** Si es false, omite borde/sombra (útil dentro de tarjetas existentes). */
  bordered?: boolean;
}

/**
 * Contenedor estándar de tablas con scroll vertical/horizontal y cabecera fija.
 * Aplica `sticky` a los `th` para que la cabecera quede visible al desplazarse.
 */
export function TableScroll({
  children,
  maxHeightClassName = 'max-h-[32rem]',
  className = '',
  bordered = true,
}: Props) {
  const borde = bordered ? 'rounded-xl border border-slate-200 bg-white shadow-sm' : '';

  return (
    <div
      className={`${borde} ${maxHeightClassName} overflow-auto [&_thead_th]:sticky [&_thead_th]:top-0 [&_thead_th]:z-10 [&_thead_th]:bg-slate-50 ${className}`}
    >
      {children}
    </div>
  );
}
