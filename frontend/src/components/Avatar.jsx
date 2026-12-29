// Oude spelers zonder avatar krijgen niets
function Avatar({ id }) {
  // Meer dan 20 spelers: iedereen daarna krijgt dit icoon
  if (id === "gast") return <span className="avatar avatar-guest" aria-hidden="true">🎲</span>;
  return id ? <img className="avatar" src={`/avatars/${id}.webp`} alt="" /> : null;
}

export default Avatar;
