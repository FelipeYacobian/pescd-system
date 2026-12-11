export function formatDate(value) {
  if (!value) return '—';
  // Só com a data (AAAA-MM-DD), o JS assumiria UTC e exibiria o dia anterior no Brasil.
  const date = new Date(`${value}T00:00:00`);
  if (Number.isNaN(date.getTime())) return value;
  return date.toLocaleDateString('pt-BR');
}

export function formatDateTime(value) {
  if (!value) return '—';
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return value;
  return date.toLocaleString('pt-BR');
}

// Rótulos das notas (espelha o enum GradeOption do back-end).
export const GRADE_OPTIONS = [
  { value: 'A', label: 'A — Excelente' },
  { value: 'B', label: 'B — Bom' },
  { value: 'C', label: 'C — Regular' },
  { value: 'D', label: 'D — Insuficiente' },
  { value: 'E', label: 'E — Reprovado' },
];
