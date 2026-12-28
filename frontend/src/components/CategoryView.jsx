import { BACKEND_URL } from "../config";

function CategoryView({ category, image }) {
  return (
    <div className="screen-page category-view">
      <p className="muted">Volgende ronde</p>
      <h1>{category}</h1>
      {image && <img src={`${BACKEND_URL}${image}`} alt="" />}
    </div>
  );
}

export default CategoryView;
