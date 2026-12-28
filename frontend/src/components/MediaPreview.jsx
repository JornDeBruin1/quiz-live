import { useEffect, useState } from "react";
import { BACKEND_URL } from "../config";

// Voorbeeld van een gekozen bestand of van al opgeslagen media (zonder autoplay)
function MediaPreview({ file, url, type }) {
  const [local, setLocal] = useState(null);

  useEffect(() => {
    if (!file) return;
    const src = URL.createObjectURL(file);
    setLocal({ file, src });
    return () => URL.revokeObjectURL(src);
  }, [file]);

  const src = file ? local?.file === file && local.src : url && `${BACKEND_URL}${url}`;
  const kind = file ? file.type.split("/")[0] : type;
  if (!src) return null;

  if (kind === "image") return <img className="media-preview" src={src} alt="Voorbeeld" />;
  if (kind === "audio") return <audio src={src} controls />;
  return <video className="media-preview" src={src} controls />;
}

export default MediaPreview;
