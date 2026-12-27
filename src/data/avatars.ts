import avatarBlue from '../assets/images/brplay_avatar_blue_1798411402363.jpg';
import avatarRed from '../assets/images/brplay_avatar_red_1798411402465.jpg';
import avatarGreen from '../assets/images/brplay_avatar_green_1798411402648.jpg';
import avatarOrange from '../assets/images/brplay_avatar_orange_1798411402467.jpg';

export const BUILTIN_AVATAR_URLS = [
  avatarBlue,
  avatarRed,
  avatarGreen,
  avatarOrange,
];

export const isImageAvatar = (value: string): boolean => {
  return (
    value.startsWith('http://') ||
    value.startsWith('https://') ||
    value.startsWith('/') ||
    value.startsWith('data:image/') ||
    value.includes('.jpg') ||
    value.includes('.png') ||
    value.includes('.webp')
  );
};
