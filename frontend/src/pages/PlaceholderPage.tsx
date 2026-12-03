interface PlaceholderPageProps {
  title: string;
  milestone: string;
}

export function PlaceholderPage({ title, milestone }: PlaceholderPageProps) {
  return (
    <div className="rounded-xl border border-dashed border-slate-300 bg-white p-8">
      <h1 className="text-xl font-bold text-slate-900">{title}</h1>
      <p className="mt-2 text-sm text-slate-600">
        Módulo planificado para el <strong>{milestone}</strong>.
      </p>
    </div>
  );
}
