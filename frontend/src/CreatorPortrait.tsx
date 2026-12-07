import { useState } from "react";
import type { LucideIcon } from "lucide-react";

type CreatorPortraitProps = {
  url?: string | null;
  icon: LucideIcon;
  loading?: "eager" | "lazy";
};

function PortraitImage({ url, loading }: { url: string; loading: "eager" | "lazy" }) {
  const [failed, setFailed] = useState(false);

  if (failed) return null;

  return <img src={url} alt="" loading={loading} decoding="async" onError={() => setFailed(true)} />;
}

export default function CreatorPortrait({ url, icon: Icon, loading = "eager" }: CreatorPortraitProps) {
  return (
    <span className="creator-portrait" aria-hidden="true">
      <Icon className="creator-portrait-icon" size={30} strokeWidth={1.5} />
      {url ? <PortraitImage key={url} url={url} loading={loading} /> : null}
    </span>
  );
}
