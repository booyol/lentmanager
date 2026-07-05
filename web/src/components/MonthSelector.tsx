interface Props {
  selected: string // "YYYY-MM"
  onSelect: (yearMonth: string) => void
}

function shiftMonth(yearMonth: string, delta: number): string {
  const [y, m] = yearMonth.split('-').map(Number)
  const date = new Date(y, m - 1 + delta, 1)
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}`
}

function label(yearMonth: string): { month: string; year: string } {
  const [y, m] = yearMonth.split('-').map(Number)
  return { month: `${m}월`, year: `${String(y).slice(2)}'` }
}

export function MonthSelector({ selected, onSelect }: Props) {
  const months = Array.from({ length: 9 }, (_, i) => shiftMonth(currentYearMonth(), i - 6))

  return (
    <div className="month-selector">
      {months.map((ym) => {
        const l = label(ym)
        return (
          <button
            key={ym}
            className={`month-chip ${ym === selected ? 'selected' : ''}`}
            onClick={() => onSelect(ym)}
          >
            <span>{l.month}</span>
            <span>{l.year}</span>
          </button>
        )
      })}
    </div>
  )
}

export function currentYearMonth(): string {
  const now = new Date()
  return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`
}
