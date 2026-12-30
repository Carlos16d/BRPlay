import React from 'react';
import { PROFILE_COLORS } from '../types/models';
import { isImageAvatar } from '../data/avatars';

interface ProfileAvatarViewProps {
  avatar: string;
  colorIndex: number;
  name: string;
  size?: number;
  rounded?: string;
  className?: string;
  borderWhite?: boolean;
}

export const ProfileAvatarView: React.FC<ProfileAvatarViewProps> = ({
  avatar,
  colorIndex,
  name,
  size = 110,
  rounded = 'rounded-lg',
  className = '',
  borderWhite = false,
}) => {
  const [imgFailed, setImgFailed] = React.useState(false);
  const bg = PROFILE_COLORS[colorIndex % PROFILE_COLORS.length] ?? PROFILE_COLORS[0];
  const showImage = isImageAvatar(avatar) && !imgFailed;

  React.useEffect(() => {
    setImgFailed(false);
  }, [avatar]);

  return (
    <div
      style={{
        width: size,
        height: size,
        backgroundColor: bg,
      }}
      className={`relative overflow-hidden flex items-center justify-center shrink-0 select-none ${rounded} ${
        borderWhite ? 'ring-2 ring-white' : ''
      } ${className}`}
    >
      {showImage ? (
        <img
          src={avatar}
          alt={name}
          referrerPolicy="no-referrer"
          loading="lazy"
          decoding="async"
          onError={() => setImgFailed(true)}
          className="w-full h-full object-cover"
        />
      ) : (
        <span
          style={{ fontSize: Math.max(14, Math.round(size * 0.48)) }}
          className="leading-none"
          aria-hidden="true"
        >
          {isImageAvatar(avatar) ? name.slice(0, 1).toUpperCase() || '👤' : avatar}
        </span>
      )}
    </div>
  );
};
