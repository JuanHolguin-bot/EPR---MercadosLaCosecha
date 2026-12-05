import { useEffect, useMemo, useState } from 'react';
import type { ReactNode } from 'react';
import type { EChartsCoreOption } from 'echarts/core';
import {
  AlertTriangle,
  BarChart3,
  Download,
  Percent,
  PackageX,
  Receipt,
  RefreshCw,
  Snowflake,
  Truck,
} from 'lucide-react';
import { analiticaApi } from '../services/analiticaApi';
import { inventarioApi } from '../services/inventarioApi';
import type { Categoria } from '../types/inventario';
import type { Sucursal } from '../types/auth';
import type { DashboardResponse } from '../types/analitica';
import { EChart } from '../components/dashboard/EChart';
import { KpiCard } from '../components/dashboard/KpiCard';

type Preset = 'hoy' | '7d' | 'mes' | 'custom';

const PRESETS: { key: Preset; label: string }[] = [
  { key: 'hoy', label: 'Hoy' },
  { key: '7d', label: 'Últimos 7 días' },
  { key: 'mes', label: 'Mes actual' },
  { key: 'custom', label: 'Rango personalizado' },
];

const money = new Intl.NumberFormat('es-CO', {
  style: 'currency',
  currency: 'COP',
  maximumFractionDigits: 0,
});

const compact = new Intl.NumberFormat('es-CO', {
  notation: 'compact',
  maximumFractionDigits: 1,
});

function formatMoney(value: number | null | undefined): string {
  return money.format(value ?? 0);
}

function formatPercent(value: number | null | undefined): string {
  return `${(value ?? 0).toFixed(2)}%`;
}

function toIso(date: Date): string {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

function rangoPreset(preset: Preset): { desde: string; hasta: string } {
  const hoy = new Date();
  if (preset === 'hoy') {
    return { desde: toIso(hoy), hasta: toIso(hoy) };
  }
  if (preset === '7d') {
    const desde = new Date(hoy);
    desde.setDate(hoy.getDate() - 6);
    return { desde: toIso(desde), hasta: toIso(hoy) };
  }
  const primero = new Date(hoy.getFullYear(), hoy.getMonth(), 1);
  return { desde: toIso(primero), hasta: toIso(hoy) };
}

function csvCell(value: string | number | null | undefined): string {
  const text = value === null || value === undefined ? '' : String(value);
  return `"${text.replace(/"/g, '""')}"`;
}

const COLORS = ['#059669', '#0ea5e9', '#f59e0b', '#8b5cf6', '#ef4444', '#14b8a6', '#6366f1', '#ec4899'];

export function DashboardPage() {
  const [preset, setPreset] = useState<Preset>('mes');
  const [desde, setDesde] = useState(() => rangoPreset('mes').desde);
  const [hasta, setHasta] = useState(() => rangoPreset('mes').hasta);
  const [sucursalId, setSucursalId] = useState<number | null>(null);
  const [categoriaId, setCategoriaId] = useState<number | null>(null);
  const [diasInactividad, setDiasInactividad] = useState(30);
  const [sucursales, setSucursales] = useState<Sucursal[]>([]);
  const [categorias, setCategorias] = useState<Categoria[]>([]);
  const [data, setData] = useState<DashboardResponse | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    Promise.all([inventarioApi.listarSucursales(), inventarioApi.listarCategorias()])
      .then(([s, c]) => {
        setSucursales(s);
        setCategorias(c);
      })
      .catch((err) => setError(err instanceof Error ? err.message : 'Error cargando catálogos'));
  }, []);

  useEffect(() => {
    const controller = { cancelled: false };
    setLoading(true);
    const timeout = setTimeout(() => {
      analiticaApi
        .dashboard({ desde, hasta, sucursalId, categoriaId, diasInactividad })
        .then((respuesta) => {
          if (!controller.cancelled) {
            setData(respuesta);
            setError(null);
          }
        })
        .catch((err) => {
          if (!controller.cancelled) {
            setError(err instanceof Error ? err.message : 'Error cargando el dashboard');
          }
        })
        .finally(() => {
          if (!controller.cancelled) setLoading(false);
        });
    }, 300);
    return () => {
      controller.cancelled = true;
      clearTimeout(timeout);
    };
  }, [desde, hasta, sucursalId, categoriaId, diasInactividad]);

  const aplicarPreset = (nuevo: Preset) => {
    setPreset(nuevo);
    if (nuevo !== 'custom') {
      const rango = rangoPreset(nuevo);
      setDesde(rango.desde);
      setHasta(rango.hasta);
    }
  };

  const opciones = useMemo(() => {
    if (!data) return null;
    const ventasPorSucursal: EChartsCoreOption = {
      grid: { left: 48, right: 16, top: 24, bottom: 32 },
      tooltip: { trigger: 'axis', valueFormatter: (v: unknown) => formatMoney(Number(v)) },
      xAxis: { type: 'category', data: data.ventas.porSucursal.map((s) => s.nombre) },
      yAxis: { type: 'value', axisLabel: { formatter: (v: number) => compact.format(v) } },
      series: [
        {
          type: 'bar',
          data: data.ventas.porSucursal.map((s, i) => ({
            value: s.total,
            itemStyle: { color: COLORS[i % COLORS.length] },
          })),
          borderRadius: [6, 6, 0, 0],
          barMaxWidth: 56,
        },
      ],
    };

    const tendencia: EChartsCoreOption = {
      grid: { left: 56, right: 16, top: 24, bottom: 32 },
      tooltip: { trigger: 'axis', valueFormatter: (v: unknown) => formatMoney(Number(v)) },
      xAxis: {
        type: 'category',
        data: data.ticketPromedio.tendencia.map((p) => p.fecha),
        axisLabel: { hideOverlap: true },
      },
      yAxis: { type: 'value', axisLabel: { formatter: (v: number) => compact.format(v) } },
      series: [
        {
          type: 'line',
          smooth: true,
          symbol: 'none',
          data: data.ticketPromedio.tendencia.map((p) => p.ticketPromedio),
          lineStyle: { color: '#0ea5e9', width: 2 },
          areaStyle: { color: 'rgba(14,165,233,0.12)' },
        },
      ],
    };

    const bajaRotacion: EChartsCoreOption = {
      tooltip: { trigger: 'item', valueFormatter: (v: unknown) => formatMoney(Number(v)) },
      legend: { bottom: 0, type: 'scroll', textStyle: { fontSize: 11 } },
      series: [
        {
          type: 'pie',
          radius: ['42%', '68%'],
          center: ['50%', '44%'],
          data: data.bajaRotacion.porCategoria.map((c, i) => ({
            name: c.categoria,
            value: c.capital,
            itemStyle: { color: COLORS[i % COLORS.length] },
          })),
          label: { formatter: '{b}\n{d}%', fontSize: 10 },
        },
      ],
    };

    const margen: EChartsCoreOption = {
      grid: { left: 56, right: 16, top: 32, bottom: 48 },
      tooltip: { trigger: 'axis', valueFormatter: (v: unknown) => formatMoney(Number(v)) },
      legend: { top: 0, textStyle: { fontSize: 11 } },
      xAxis: {
        type: 'category',
        data: data.margen.porCategoria.map((c) => c.categoria),
        axisLabel: { rotate: 30, fontSize: 10 },
      },
      yAxis: { type: 'value', axisLabel: { formatter: (v: number) => compact.format(v) } },
      series: [
        {
          name: 'Ventas (sin IVA)',
          type: 'bar',
          data: data.margen.porCategoria.map((c) => c.ventas),
          itemStyle: { color: '#059669' },
          barMaxWidth: 28,
        },
        {
          name: 'Costo de ventas',
          type: 'bar',
          data: data.margen.porCategoria.map((c) => c.costo),
          itemStyle: { color: '#f59e0b' },
          barMaxWidth: 28,
        },
      ],
    };

    const proveedores = [...data.proveedores.porProveedor].slice(0, 10);
    const proveedoresChart: EChartsCoreOption = {
      grid: { left: 150, right: 24, top: 16, bottom: 24 },
      tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' }, valueFormatter: (v: unknown) => `${Number(v).toFixed(1)}%` },
      xAxis: { type: 'value', max: 100, axisLabel: { formatter: '{value}%' } },
      yAxis: {
        type: 'category',
        data: proveedores.map((p) => p.razonSocial),
        axisLabel: { fontSize: 10, width: 130, overflow: 'truncate' },
      },
      series: [
        {
          type: 'bar',
          data: proveedores.map((p) => ({
            value: p.cumplimiento,
            itemStyle: {
              color: p.cumplimiento >= 80 ? '#059669' : p.cumplimiento >= 60 ? '#f59e0b' : '#ef4444',
            },
          })),
          barMaxWidth: 18,
          borderRadius: [0, 6, 6, 0],
        },
      ],
    };

    return { ventasPorSucursal, tendencia, bajaRotacion, margen, proveedoresChart };
  }, [data]);

  const exportarCsv = () => {
    if (!data) return;
    const rows: string[][] = [];
    rows.push(['Filtros']);
    rows.push(['Desde', data.filtros.desde]);
    rows.push(['Hasta', data.filtros.hasta]);
    rows.push([
      'Sucursal',
      data.filtros.sucursalId ? sucursales.find((s) => s.id === data.filtros.sucursalId)?.nombre ?? '' : 'Consolidado',
    ]);
    rows.push([
      'Categoría',
      data.filtros.categoriaId ? categorias.find((c) => c.id === data.filtros.categoriaId)?.nombre ?? '' : 'Todas',
    ]);
    rows.push([]);

    rows.push(['KPI 1: Ventas por sucursal']);
    rows.push(['Sucursal', 'Ventas', 'Facturas']);
    data.ventas.porSucursal.forEach((s) => rows.push([s.nombre, String(s.total), String(s.facturas)]));
    rows.push(['TOTAL', String(data.ventas.total), String(data.ventas.facturas)]);
    rows.push([]);

    rows.push(['KPI 2: Ticket promedio', String(data.ticketPromedio.valor)]);
    rows.push([]);

    rows.push(['KPI 3: Agotamiento']);
    rows.push(['Porcentaje', String(data.agotamiento.porcentaje), 'Alerta', data.agotamiento.alerta]);
    rows.push(['Sucursal', 'Producto', 'Categoría', 'Stock actual', 'Stock mínimo', 'Faltante']);
    data.agotamiento.topRiesgo.forEach((p) =>
      rows.push([p.sucursal, p.producto, p.categoria, String(p.stockActual), String(p.stockMinimo), String(p.faltante)]),
    );
    rows.push([]);

    rows.push(['KPI 4: Baja rotación', String(data.bajaRotacion.capitalInmovilizado)]);
    rows.push(['Categoría', 'Capital', 'Productos']);
    data.bajaRotacion.porCategoria.forEach((c) => rows.push([c.categoria, String(c.capital), String(c.productos)]));
    rows.push([]);

    rows.push(['KPI 5: Margen bruto']);
    rows.push(['Categoría', 'Ventas sin IVA', 'Costo', 'Margen %']);
    data.margen.porCategoria.forEach((c) =>
      rows.push([c.categoria, String(c.ventas), String(c.costo), String(c.margenPorcentaje)]),
    );
    rows.push(['TOTAL', String(data.margen.ventasBase), String(data.margen.costoVentas), String(data.margen.porcentaje)]);
    rows.push([]);

    rows.push(['KPI 6: Cumplimiento de proveedores', String(data.proveedores.cumplimiento)]);
    rows.push(['Proveedor', 'Recibidas', 'A tiempo', 'Cumplimiento %']);
    data.proveedores.porProveedor.forEach((p) =>
      rows.push([p.razonSocial, String(p.recibidas), String(p.aTiempo), String(p.cumplimiento)]),
    );

    const contenido = rows.map((fila) => fila.map(csvCell).join(';')).join('\r\n');
    const blob = new Blob([`\uFEFF${contenido}`], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `dashboard-kpis_${data.filtros.desde}_${data.filtros.hasta}.csv`;
    link.click();
    URL.revokeObjectURL(url);
  };

  const agotamientoTone =
    data?.agotamiento.alerta === 'ROJO' ? 'rose' : data?.agotamiento.alerta === 'AMARILLO' ? 'amber' : 'emerald';

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Dashboard Analítico y KPIs</h1>
          <p className="text-sm text-slate-500">
            Ventas, ticket promedio, agotamiento, baja rotación, margen bruto y cumplimiento de proveedores.
          </p>
        </div>
        <button
          onClick={exportarCsv}
          disabled={!data}
          className="inline-flex items-center gap-2 rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white shadow-sm hover:bg-emerald-700 disabled:opacity-50"
        >
          <Download className="h-4 w-4" />
          Exportar CSV
        </button>
      </div>

      <section className="rounded-xl bg-white p-4 shadow-sm ring-1 ring-slate-200">
        <div className="flex flex-wrap items-end gap-4">
          <div className="flex flex-wrap gap-1">
            {PRESETS.map((p) => (
              <button
                key={p.key}
                onClick={() => aplicarPreset(p.key)}
                className={`rounded-lg px-3 py-1.5 text-xs font-semibold transition ${
                  preset === p.key ? 'bg-emerald-600 text-white' : 'bg-slate-100 text-slate-600 hover:bg-slate-200'
                }`}
              >
                {p.label}
              </button>
            ))}
          </div>

          <label className="text-xs font-medium text-slate-600">
            Desde
            <input
              type="date"
              value={desde}
              onChange={(e) => {
                setDesde(e.target.value);
                setPreset('custom');
              }}
              className="ml-2 rounded-lg border border-slate-300 px-2 py-1 text-sm text-slate-800"
            />
          </label>
          <label className="text-xs font-medium text-slate-600">
            Hasta
            <input
              type="date"
              value={hasta}
              onChange={(e) => {
                setHasta(e.target.value);
                setPreset('custom');
              }}
              className="ml-2 rounded-lg border border-slate-300 px-2 py-1 text-sm text-slate-800"
            />
          </label>

          <label className="text-xs font-medium text-slate-600">
            Sucursal
            <select
              value={sucursalId ?? ''}
              onChange={(e) => setSucursalId(e.target.value ? Number(e.target.value) : null)}
              className="ml-2 rounded-lg border border-slate-300 px-2 py-1 text-sm text-slate-800"
            >
              <option value="">Consolidado</option>
              {sucursales.map((s) => (
                <option key={s.id} value={s.id}>
                  {s.nombre}
                </option>
              ))}
            </select>
          </label>

          <label className="text-xs font-medium text-slate-600">
            Categoría
            <select
              value={categoriaId ?? ''}
              onChange={(e) => setCategoriaId(e.target.value ? Number(e.target.value) : null)}
              className="ml-2 rounded-lg border border-slate-300 px-2 py-1 text-sm text-slate-800"
            >
              <option value="">Todas</option>
              {categorias.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.nombre}
                </option>
              ))}
            </select>
          </label>

          <label className="text-xs font-medium text-slate-600">
            Inactividad
            <select
              value={diasInactividad}
              onChange={(e) => setDiasInactividad(Number(e.target.value))}
              className="ml-2 rounded-lg border border-slate-300 px-2 py-1 text-sm text-slate-800"
            >
              <option value={30}>30 días</option>
              <option value={60}>60 días</option>
              <option value={90}>90 días</option>
            </select>
          </label>

          {loading && (
            <span className="inline-flex items-center gap-1 text-xs font-medium text-emerald-700">
              <RefreshCw className="h-3.5 w-3.5 animate-spin" />
              Actualizando
            </span>
          )}
        </div>
      </section>

      {error && (
        <div className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">{error}</div>
      )}

      {!data && !error && (
        <div className="rounded-xl bg-white p-10 text-center text-sm text-slate-500 shadow-sm ring-1 ring-slate-200">
          Cargando indicadores…
        </div>
      )}

      {data && opciones && (
        <div className="space-y-6">
          <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
            <KpiCard
              title="Ventas totales"
              value={formatMoney(data.ventas.total)}
              subtitle={`${data.ventas.facturas.toLocaleString('es-CO')} facturas`}
              icon={BarChart3}
              tone="emerald"
            />
            <KpiCard
              title="Ticket promedio"
              value={formatMoney(data.ticketPromedio.valor)}
              subtitle="Promedio por factura"
              icon={Receipt}
              tone="sky"
            />
            <KpiCard
              title="Agotamiento / stockout"
              value={formatPercent(data.agotamiento.porcentaje)}
              subtitle={`${data.agotamiento.productosEnRiesgo} de ${data.agotamiento.totalProductos} productos en riesgo`}
              icon={PackageX}
              tone={agotamientoTone}
              badge={`Alerta ${data.agotamiento.alerta}`}
            />
            <KpiCard
              title="Capital inmovilizado"
              value={formatMoney(data.bajaRotacion.capitalInmovilizado)}
              subtitle={`${data.bajaRotacion.productosSinRotacion} productos sin rotación (${data.bajaRotacion.diasInactividad} días)`}
              icon={Snowflake}
              tone="violet"
            />
            <KpiCard
              title="Margen bruto comercial"
              value={formatPercent(data.margen.porcentaje)}
              subtitle={`Ventas ${formatMoney(data.margen.ventasBase)} · Costo ${formatMoney(data.margen.costoVentas)}`}
              icon={Percent}
              tone="emerald"
            />
            <KpiCard
              title="Cumplimiento proveedores"
              value={formatPercent(data.proveedores.cumplimiento)}
              subtitle={`${data.proveedores.ordenesATiempo} de ${data.proveedores.ordenesRecibidas} órdenes a tiempo`}
              icon={Truck}
              tone="amber"
            />
          </div>

          <div className="grid gap-6 xl:grid-cols-2">
            <Panel title="KPI 1 · Ventas por sucursal" subtitle="Ingresos brutos consolidados">
              <EChart option={opciones.ventasPorSucursal} />
            </Panel>

            <Panel title="KPI 2 · Tendencia del ticket promedio" subtitle="Consumo medio por factura">
              {data.ticketPromedio.tendencia.length > 0 ? (
                <EChart option={opciones.tendencia} />
              ) : (
                <Empty />
              )}
            </Panel>
          </div>

          <Panel
            title="KPI 3 · Productos en riesgo crítico"
            subtitle="Top 10 priorizado por falta de stock, con foco en Centro y Belén"
          >
            <div className="overflow-x-auto">
              <table className="min-w-full text-sm">
                <thead>
                  <tr className="border-b border-slate-200 text-left text-xs uppercase text-slate-500">
                    <th className="py-2 pr-4">Sucursal</th>
                    <th className="py-2 pr-4">Producto</th>
                    <th className="py-2 pr-4">Categoría</th>
                    <th className="py-2 pr-4 text-right">Stock</th>
                    <th className="py-2 pr-4 text-right">Mínimo</th>
                    <th className="py-2 text-right">Faltante</th>
                  </tr>
                </thead>
                <tbody>
                  {data.agotamiento.topRiesgo.map((p) => (
                    <tr key={`${p.sucursalId}-${p.productoId}`} className="border-b border-slate-100">
                      <td className="py-2 pr-4 text-slate-600">{p.sucursal}</td>
                      <td className="py-2 pr-4 font-medium text-slate-800">{p.producto}</td>
                      <td className="py-2 pr-4 text-slate-600">{p.categoria}</td>
                      <td className={`py-2 pr-4 text-right font-semibold ${p.stockActual <= 0 ? 'text-rose-600' : 'text-slate-700'}`}>
                        {p.stockActual}
                      </td>
                      <td className="py-2 pr-4 text-right text-slate-600">{p.stockMinimo}</td>
                      <td className="py-2 text-right font-semibold text-rose-600">{p.faltante}</td>
                    </tr>
                  ))}
                  {data.agotamiento.topRiesgo.length === 0 && (
                    <tr>
                      <td colSpan={6} className="py-6 text-center text-slate-500">
                        Sin productos en riesgo para los filtros seleccionados.
                      </td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>
          </Panel>

          <div className="grid gap-6 xl:grid-cols-2">
            <Panel title="KPI 4 · Capital inmovilizado por categoría" subtitle="Baja rotación (orden ascendente)">
              {data.bajaRotacion.porCategoria.length > 0 ? <EChart option={opciones.bajaRotacion} /> : <Empty />}
            </Panel>

            <Panel title="KPI 5 · Ventas vs costo por categoría" subtitle="Margen bruto sobre ventas sin IVA">
              {data.margen.porCategoria.length > 0 ? <EChart option={opciones.margen} height={320} /> : <Empty />}
            </Panel>
          </div>

          <div className="grid gap-6 xl:grid-cols-2">
            <Panel title="KPI 6 · Cumplimiento por proveedor" subtitle="Peores 10 proveedores (OTIF)">
              {data.proveedores.porProveedor.length > 0 ? (
                <EChart option={opciones.proveedoresChart} height={360} />
              ) : (
                <Empty />
              )}
            </Panel>

            <Panel title="Detalle de inventario inmovilizado" subtitle="Mayor capital retenido">
              <div className="max-h-[360px] overflow-auto">
                <table className="min-w-full text-sm">
                  <thead className="sticky top-0 bg-white">
                    <tr className="border-b border-slate-200 text-left text-xs uppercase text-slate-500">
                      <th className="py-2 pr-3">Producto</th>
                      <th className="py-2 pr-3">Sucursal</th>
                      <th className="py-2 pr-3 text-right">Capital</th>
                      <th className="py-2 text-right">Última venta</th>
                    </tr>
                  </thead>
                  <tbody>
                    {data.bajaRotacion.detalle.map((p) => (
                      <tr key={`${p.sucursalId}-${p.productoId}`} className="border-b border-slate-100">
                        <td className="py-2 pr-3 font-medium text-slate-800">{p.producto}</td>
                        <td className="py-2 pr-3 text-slate-600">{p.sucursal}</td>
                        <td className="py-2 pr-3 text-right text-slate-700">{formatMoney(p.capital)}</td>
                        <td className="py-2 text-right text-slate-600">{p.fechaUltimaVenta ?? 'Sin ventas'}</td>
                      </tr>
                    ))}
                    {data.bajaRotacion.detalle.length === 0 && (
                      <tr>
                        <td colSpan={4} className="py-6 text-center text-slate-500">
                          Sin inventario inmovilizado para los filtros seleccionados.
                        </td>
                      </tr>
                    )}
                  </tbody>
                </table>
              </div>
            </Panel>
          </div>

          <p className="flex items-center gap-2 text-xs text-slate-400">
            <AlertTriangle className="h-3.5 w-3.5" />
            Generado el {new Date(data.generadoEn).toLocaleString('es-CO')}. El margen usa el costo promedio actual del
            inventario, no el costo histórico al momento de la venta.
          </p>
        </div>
      )}
    </div>
  );
}

function Panel({ title, subtitle, children }: { title: string; subtitle?: string; children: ReactNode }) {
  return (
    <section className="rounded-xl bg-white p-4 shadow-sm ring-1 ring-slate-200">
      <div className="mb-3">
        <h2 className="text-sm font-bold text-slate-900">{title}</h2>
        {subtitle && <p className="text-xs text-slate-500">{subtitle}</p>}
      </div>
      {children}
    </section>
  );
}

function Empty() {
  return <div className="flex h-40 items-center justify-center text-sm text-slate-400">Sin datos para mostrar</div>;
}
