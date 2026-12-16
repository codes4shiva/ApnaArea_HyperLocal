import React, { useState } from 'react';
import { Image as ImageIcon } from 'lucide-react';

interface SafeImageProps {
  src?: string;
  alt: string;
  className?: string;
  fallbackBgColor?: string;
  onError?: () => void;
}

/**
 * SafeImage component wraps img tag with error handling
 * Shows a neutral placeholder card if image fails to load
 */
export default function SafeImage({
  src,
  alt,
  className = '',
  fallbackBgColor = 'bg-slate-200',
  onError,
}: SafeImageProps) {
  const [imageError, setImageError] = useState(false);

  const handleError = () => {
    setImageError(true);
    onError?.();
  };

  if (imageError || !src) {
    return (
      <div
        className={`${className} ${fallbackBgColor} flex items-center justify-center`}
        title={alt}
      >
        <ImageIcon size={24} className="text-slate-400" />
      </div>
    );
  }

  return (
    <img
      src={src}
      alt={alt}
      className={className}
      onError={handleError}
    />
  );
}
