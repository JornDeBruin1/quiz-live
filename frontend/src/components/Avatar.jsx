// Oude spelers zonder avatar krijgen niets
function Avatar({ id }) {
  return id ? <img className="avatar" src={`/avatars/${id}.webp`} alt="" /> : null;
}

export default Avatar;
