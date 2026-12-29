// Alleen CSS; vaste "willekeur" op basis van het nummer, zodat renderen voorspelbaar blijft
const COLORS = ["#7b2ff7", "#21d4fd", "#e0a800", "#ff4d8d", "#3ddc84"];

function Confetti() {
  return (
    <div className="confetti" aria-hidden="true">
      {Array.from({ length: 80 }, (_, i) => (
        <span key={i} style={{
          left: `${(i * 37) % 100}%`,
          background: COLORS[i % COLORS.length],
          animationDelay: `${((i * 53) % 40) / 10}s`,
          animationDuration: `${3 + (i % 5) * 0.5}s`,
        }} />
      ))}
    </div>
  );
}

export default Confetti;
