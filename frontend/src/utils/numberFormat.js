// 2500000,5 -> 2.500.000,5 (komma is het decimaalteken)
export function addThousandsDots(input) {
  const [whole, ...decimals] = input.replace(/[.\s]/g, "").split(",");
  const grouped = whole.replace(/\B(?=(\d{3})+(?!\d))/g, ".");
  return [grouped, ...decimals].join(",");
}
