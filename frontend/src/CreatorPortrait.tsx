import { useState, type ReactNode } from "react";
import type { CreatorRecord } from "./catalogApi";

export default function CreatorPortrait({ creator, className, fallback = null }: {
  creator: CreatorRecord;
  className: string;
  fallback?: ReactNode;
}) {
  const [failedUrl, setFailedUrl] = useState<string | null>(null);
  const url = creator.portraitUrl;
  if (!url || failedUrl === url) return <>{fallback}</>;

  return (
    <img className={className} src={url} alt="" loading="lazy"
      onError={() => setFailedUrl(url)} />
  );
}
