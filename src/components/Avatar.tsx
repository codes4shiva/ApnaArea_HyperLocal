import React, { useState } from 'react';
import { getInitials, getInitialsBgColor } from '../utils/imageUtils';

interface AvatarProps {
  url?: string;
  name?: string;
  size?: 'sm' | 'md' | 'lg';
  className?: string;
}

export default function Avatar({ url, name, size = 'md', className = '' }: AvatarProps) {
  const [imageError, setImageError] = useState(false);

  const sizeMap = {
    sm: 'w-8 h-8 text-xs',
    md: 'w-10 h-10 text-sm',
    lg: 'w-16 h-16 text-lg',
  };

  const bgColor = getInitialsBgColor(name);
  const initials = getInitials(name);

  if (imageError || !url) {
    return (
      <div
        className={`${sizeMap[size]} ${bgColor} flex items-center justify-center text-white font-bold rounded-full border border-[#e1e1de] ${className}`}
        title={name}
      >
        {initials}
      </div>
    );
  }

  return (
    <img
      src={url}
      alt={name || 'Avatar'}
      className={`${sizeMap[size]} rounded-full border border-[#e1e1de] object-cover ${className}`}
      onError={() => setImageError(true)}
      title={name}
    />
  );
}
