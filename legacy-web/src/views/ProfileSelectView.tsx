import React from 'react';
import { Lock, Plus, X, Trash2, Pencil, Baby, Volume2, Subtitles, Smile } from 'lucide-react';
import {
  Avatar,
  PROFILE_COLORS,
  PROFILE_EMOJI_AVATARS,
  SUPPORTED_LANGUAGES,
  UserProfile,
} from '../types/models';
import { ProfileAvatarView } from '../components/ProfileAvatarView';

interface ProfileSelectViewProps {
  profiles: UserProfile[];
  avatars: Avatar[];
  onSelectProfile: (profile: UserProfile) => void;
  onSaveProfiles: (profiles: UserProfile[]) => void;
  showToast: (msg: string) => void;
}

interface LaunchAnimState {
  profile: UserProfile;
  startX: number;
  startY: number;
  startSize: number;
  phase: 'start' | 'center' | 'drop';
}

export const ProfileSelectView: React.FC<ProfileSelectViewProps> = ({
  profiles,
  avatars,
  onSelectProfile,
  onSaveProfiles,
  showToast,
}) => {
  const [isManaging, setIsManaging] = React.useState(false);
  const [pinTarget, setPinTarget] = React.useState<UserProfile | null>(null);
  const [pinValue, setPinValue] = React.useState('');
  const [createOpen, setCreateOpen] = React.useState(false);
  const [newName, setNewName] = React.useState('');
  const [newAvatar, setNewAvatar] = React.useState(avatars[0]?.imageUrl ?? '🍿');
  const [editingProfile, setEditingProfile] = React.useState<UserProfile | null>(null);
  const [editSubView, setEditSubView] = React.useState<
    'menu' | 'name' | 'avatar' | 'pin' | 'audio' | 'subtitle'
  >('menu');
  const [editInput, setEditInput] = React.useState('');
  const [deleteConfirm, setDeleteConfirm] = React.useState<UserProfile | null>(null);

  // Authentic Netflix FLIP profile expansion animation state
  const tileRefs = React.useRef<Record<number, HTMLButtonElement | null>>({});
  const [launching, setLaunching] = React.useState<LaunchAnimState | null>(null);

  const avatarChoices = React.useMemo(() => {
    const imgs = avatars.map((a) => a.imageUrl).filter(Boolean);
    return [...imgs, ...PROFILE_EMOJI_AVATARS];
  }, [avatars]);

  const startNetflixLaunch = React.useCallback(
    (profile: UserProfile) => {
      const btn = tileRefs.current[profile.id];
      const rect = btn?.getBoundingClientRect();
      const startX = rect
        ? rect.left + rect.width / 2
        : window.innerWidth / 2;
      const startY = rect
        ? rect.top + rect.height / 2
        : window.innerHeight / 2;
      const startSize = rect ? rect.width : 128;

      setLaunching({
        profile,
        startX,
        startY,
        startSize,
        phase: 'start',
      });

      // Phase 1: Glide from tile position straight to dead center while expanding
      requestAnimationFrame(() => {
        requestAnimationFrame(() => {
          setLaunching((prev) => (prev ? { ...prev, phase: 'center' } : null));
        });
      });

      // Phase 2: Hold briefly with Netflix pulse, then drop smoothly into position
      window.setTimeout(() => {
        setLaunching((prev) => (prev ? { ...prev, phase: 'drop' } : null));
      }, 860);

      // Phase 3: Enter Home smoothly
      window.setTimeout(() => {
        onSelectProfile(profile);
      }, 1280);
    },
    [onSelectProfile],
  );

  const handleTileClick = (profile: UserProfile) => {
    if (launching) return;
    if (isManaging) {
      setEditingProfile(profile);
      setEditSubView('menu');
      return;
    }
    if (profile.pin) {
      setPinValue('');
      setPinTarget(profile);
      return;
    }
    startNetflixLaunch(profile);
  };

  const handlePinSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!pinTarget) return;
    if (pinValue === pinTarget.pin) {
      const chosen = pinTarget;
      setPinTarget(null);
      setPinValue('');
      startNetflixLaunch(chosen);
    } else {
      showToast('PIN incorreto');
    }
  };

  const handleCreateProfile = (e: React.FormEvent) => {
    e.preventDefault();
    const created: UserProfile = {
      id: Date.now(),
      name: newName.trim() || `Perfil ${profiles.length + 1}`,
      avatarEmoji: newAvatar,
      colorIndex: profiles.length % PROFILE_COLORS.length,
      pin: null,
      isKidsMode: false,
      audioLanguage: 'pt-BR',
      subtitleLanguage: 'pt-BR',
      isActive: true,
    };
    onSaveProfiles([...profiles, created]);
    setCreateOpen(false);
    setNewName('');
    showToast('Perfil criado!');
  };

  const updateProfile = (id: number, updater: (p: UserProfile) => UserProfile) => {
    const next = profiles.map((p) => (p.id === id ? updater(p) : p));
    onSaveProfiles(next);
    const updated = next.find((p) => p.id === id) ?? null;
    setEditingProfile(updated);
  };

  const handleDeleteProfile = (profile: UserProfile) => {
    const next = profiles.filter((p) => p.id !== profile.id);
    onSaveProfiles(next);
    setDeleteConfirm(null);
    setEditingProfile(null);
    showToast('Perfil excluído!');
  };

  const centerTargetSize = Math.min(200, Math.round(window.innerWidth * 0.48));
  const launchScale = launching
    ? launching.phase === 'start'
      ? 1
      : launching.phase === 'center'
      ? centerTargetSize / launching.startSize
      : 0.24
    : 1;

  const launchX = launching
    ? launching.phase === 'start'
      ? launching.startX
      : launching.phase === 'center'
      ? window.innerWidth / 2
      : window.innerWidth - 78
    : 0;

  const launchY = launching
    ? launching.phase === 'start'
      ? launching.startY
      : launching.phase === 'center'
      ? window.innerHeight / 2 - 20
      : window.innerHeight - 48
    : 0;

  return (
    <div className="min-h-screen w-full bg-black flex flex-col items-center justify-center px-6 py-12 safe-top overflow-hidden">
      <div
        className={`flex flex-col items-center w-full max-w-2xl transition-all duration-300 ease-[cubic-bezier(0.22,1,0.36,1)] ${
          launching ? 'opacity-0 scale-90 pointer-events-none' : 'opacity-100 scale-100'
        }`}
      >
        <p className="text-[24px] font-extrabold text-[#E50914] tracking-[-0.03em] mb-4">BRPlay</p>
        <h1 className="text-[28px] sm:text-[34px] font-extrabold text-white text-center mb-10 tracking-tight animate-fade-slide-up">
          Quem está assistindo?
        </h1>

        <div className="grid grid-cols-2 md:grid-cols-4 gap-7 sm:gap-8 mb-12">
          {profiles.map((profile, idx) => (
            <div
              key={profile.id}
              className="flex flex-col items-center animate-profile-tile"
              style={{ animationDelay: `${idx * 65}ms` }}
            >
              <div className="relative">
                <button
                  ref={(el) => {
                    tileRefs.current[profile.id] = el;
                  }}
                  type="button"
                  onClick={() => handleTileClick(profile)}
                  className="group focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-white rounded-2xl transition-transform duration-200 ease-[cubic-bezier(0.22,1.25,0.36,1)] hover:scale-[1.06] active:scale-[0.94] shadow-2xl"
                >
                  <ProfileAvatarView
                    avatar={profile.avatarEmoji}
                    colorIndex={profile.colorIndex}
                    name={profile.name}
                    size={128}
                    rounded="rounded-2xl"
                  />
                  {isManaging && (
                    <div className="absolute inset-0 bg-black/55 rounded-2xl flex items-center justify-center backdrop-blur-[2px]">
                      <Pencil className="w-7 h-7 text-white" />
                    </div>
                  )}
                </button>

                {isManaging && (
                  <button
                    type="button"
                    onClick={() => setDeleteConfirm(profile)}
                    aria-label={`Excluir ${profile.name}`}
                    className="absolute -top-2.5 -right-2.5 w-8 h-8 rounded-full bg-[#FF3B30] text-white flex items-center justify-center shadow-xl hover:scale-110 transition-transform"
                  >
                    <X className="w-4 h-4" />
                  </button>
                )}
              </div>

              <span className="mt-3 text-[15px] font-bold text-white max-w-[136px] truncate">
                {profile.name}
              </span>

              {profile.pin && (
                <span className="mt-1 flex items-center gap-1 text-[13px] font-medium text-[#98989D]">
                  <Lock className="w-3.5 h-3.5" />
                  PIN
                </span>
              )}
              {profile.isKidsMode && (
                <span className="mt-0.5 text-[12px] font-bold text-[#2997FF]">Infantil</span>
              )}
            </div>
          ))}

          {profiles.length < 4 && !isManaging && (
            <div
              className="flex flex-col items-center animate-profile-tile"
              style={{ animationDelay: `${profiles.length * 65}ms` }}
            >
              <button
                type="button"
                onClick={() => {
                  setNewName('');
                  setNewAvatar(avatars[0]?.imageUrl ?? '🍿');
                  setCreateOpen(true);
                }}
                className="w-[128px] h-[128px] rounded-2xl liquid-glass-pill flex items-center justify-center text-white/75 hover:text-white transition-all active:scale-95"
                aria-label="Criar Perfil"
              >
                <Plus className="w-11 h-11" />
              </button>
              <span className="mt-3 text-[14px] font-semibold text-[#98989D]">Criar</span>
            </div>
          )}
        </div>

        <button
          type="button"
          onClick={() => setIsManaging((prev) => !prev)}
          className="px-6 h-12 rounded-full liquid-glass-pill text-[15px] font-bold text-white/90 hover:text-white active:scale-95 transition-all"
        >
          {isManaging ? 'Concluído' : 'Gerenciar Perfis'}
        </button>
      </div>

      {/* Netflix FLIP Expand-to-Center & Drop-to-Nav Overlay */}
      {launching && (
        <div
          className={`fixed inset-0 z-[100] bg-black transition-opacity duration-300 ${
            launching.phase === 'drop' ? 'opacity-95' : 'opacity-100'
          }`}
          aria-live="polite"
        >
          {/* Ambient radial glow behind centered profile */}
          <div
            className="pointer-events-none absolute inset-0 transition-opacity duration-500"
            style={{
              opacity: launching.phase === 'center' ? 0.55 : 0,
              background:
                'radial-gradient(circle at 50% 48%, rgba(229,9,20,0.32) 0%, rgba(0,0,0,0) 58%)',
            }}
          />

          <div
            className="fixed top-0 left-0 will-change-transform flex flex-col items-center"
            style={{
              width: launching.startSize,
              height: launching.startSize,
              transform: `translate(${launchX - launching.startSize / 2}px, ${
                launchY - launching.startSize / 2
              }px) scale(${launchScale})`,
              opacity: launching.phase === 'drop' ? 0.15 : 1,
              transition:
                launching.phase === 'center'
                  ? 'transform 480ms cubic-bezier(0.22, 1.15, 0.36, 1), opacity 250ms ease'
                  : launching.phase === 'drop'
                  ? 'transform 420ms cubic-bezier(0.55, 0.05, 0.68, 0.19), opacity 380ms ease'
                  : 'none',
            }}
          >
            <div className={launching.phase === 'center' ? 'animate-netflix-pulse' : ''}>
              <ProfileAvatarView
                avatar={launching.profile.avatarEmoji}
                colorIndex={launching.profile.colorIndex}
                name={launching.profile.name}
                size={launching.startSize}
                rounded="rounded-2xl"
                borderWhite={launching.phase === 'center'}
              />
            </div>
          </div>

          {/* Profile name + Netflix loading ring beneath the expanded avatar */}
          <div
            className="fixed left-1/2 -translate-x-1/2 flex flex-col items-center gap-4 transition-all duration-350"
            style={{
              top: `calc(50% + ${centerTargetSize / 2 + 12}px)`,
              opacity: launching.phase === 'center' ? 1 : 0,
              transform:
                launching.phase === 'center' ? 'translate(-50%, 0)' : 'translate(-50%, 16px)',
            }}
          >
            <p className="text-2xl font-bold text-white tracking-tight">
              {launching.profile.name}
            </p>
            <div className="w-8 h-8 rounded-full border-[3px] border-white/15 border-t-[#E50914] animate-netflix-spin" />
          </div>
        </div>
      )}

      {/* Dialog PIN */}
      {pinTarget && (
        <div
          className="fixed inset-0 z-50 bg-black/75 backdrop-blur-md flex items-center justify-center p-4"
          onClick={() => setPinTarget(null)}
        >
          <form
            onSubmit={handlePinSubmit}
            onClick={(e) => e.stopPropagation()}
            className="w-full max-w-xs liquid-glass-sheet rounded-[28px] p-6 space-y-4 animate-sheet-enter"
          >
            <h2 className="text-xl font-bold text-white text-center">
              PIN de {pinTarget.name}
            </h2>
            <input
              type="password"
              inputMode="numeric"
              maxLength={4}
              autoFocus
              value={pinValue}
              onChange={(e) => setPinValue(e.target.value.replace(/\D/g, '').slice(0, 4))}
              placeholder="••••"
              className="w-full h-14 br-input text-center text-3xl tracking-[0.4em]"
            />
            <div className="flex gap-2.5">
              <button
                type="button"
                onClick={() => setPinTarget(null)}
                className="flex-1 h-12 rounded-2xl bg-white/10 text-base text-white hover:bg-white/15"
              >
                Cancelar
              </button>
              <button
                type="submit"
                className="flex-1 h-12 rounded-2xl bg-[#E50914] text-base font-bold text-white hover:bg-[#c80812]"
              >
                OK
              </button>
            </div>
          </form>
        </div>
      )}

      {/* Dialog Criar Perfil */}
      {createOpen && (
        <div
          className="fixed inset-0 z-50 bg-black/75 backdrop-blur-md flex items-center justify-center p-4"
          onClick={() => setCreateOpen(false)}
        >
          <form
            onSubmit={handleCreateProfile}
            onClick={(e) => e.stopPropagation()}
            className="w-full max-w-md max-h-[85vh] overflow-y-auto br-scrollbar liquid-glass-sheet rounded-[28px] p-6 space-y-4 animate-sheet-enter"
          >
            <h2 className="text-xl font-bold text-white">Criar Perfil</h2>
            <input
              type="text"
              value={newName}
              onChange={(e) => setNewName(e.target.value)}
              placeholder="Nome do perfil"
              className="w-full h-12 px-4 br-input text-base"
            />
            <div>
              <p className="text-sm text-[#98989D] mb-2.5">Escolha um avatar:</p>
              <div className="grid grid-cols-4 sm:grid-cols-5 gap-2.5">
                {avatarChoices.map((av, idx) => (
                  <button
                    key={`${av}-${idx}`}
                    type="button"
                    onClick={() => setNewAvatar(av)}
                    className={`rounded-xl flex items-center justify-center transition-all ${
                      newAvatar === av
                        ? 'opacity-100 ring-2 ring-white scale-105'
                        : 'opacity-65 hover:opacity-100'
                    }`}
                  >
                    <ProfileAvatarView
                      avatar={av}
                      colorIndex={idx % PROFILE_COLORS.length}
                      name={newName || 'P'}
                      size={58}
                      rounded="rounded-xl"
                    />
                  </button>
                ))}
              </div>
            </div>
            <div className="flex gap-2.5 pt-2">
              <button
                type="button"
                onClick={() => setCreateOpen(false)}
                className="flex-1 h-12 rounded-2xl bg-white/10 text-base text-white hover:bg-white/15"
              >
                Cancelar
              </button>
              <button
                type="submit"
                className="flex-1 h-12 rounded-2xl bg-[#E50914] text-base font-bold text-white hover:bg-[#c80812]"
              >
                Criar
              </button>
            </div>
          </form>
        </div>
      )}

      {/* Dialog Editar Perfil */}
      {editingProfile && (
        <div
          className="fixed inset-0 z-50 bg-black/75 backdrop-blur-md flex items-center justify-center p-4"
          onClick={() => setEditingProfile(null)}
        >
          <div
            onClick={(e) => e.stopPropagation()}
            className="w-full max-w-md max-h-[85vh] overflow-y-auto br-scrollbar liquid-glass-sheet rounded-[28px] p-6 space-y-3 animate-sheet-enter"
          >
            <div className="flex items-center justify-between mb-1">
              <h2 className="text-xl font-bold text-white truncate">{editingProfile.name}</h2>
              <button
                type="button"
                onClick={() => setEditingProfile(null)}
                aria-label="Fechar"
                className="w-9 h-9 rounded-full liquid-glass-pill flex items-center justify-center text-white/80 hover:text-white"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            {editSubView === 'menu' && (
              <div className="space-y-2">
                <button
                  type="button"
                  onClick={() => {
                    setEditInput(editingProfile.name);
                    setEditSubView('name');
                  }}
                  className="w-full min-h-[50px] px-4 rounded-2xl bg-white/[0.08] hover:bg-white/[0.14] text-white text-[15px] font-semibold flex items-center gap-3 text-left"
                >
                  <Pencil className="w-5 h-5 text-[#2997FF]" />
                  Editar Nome
                </button>
                <button
                  type="button"
                  onClick={() => setEditSubView('avatar')}
                  className="w-full min-h-[50px] px-4 rounded-2xl bg-white/[0.08] hover:bg-white/[0.14] text-white text-[15px] font-semibold flex items-center gap-3 text-left"
                >
                  <Smile className="w-5 h-5 text-[#2997FF]" />
                  Trocar Avatar
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setEditInput(editingProfile.pin ?? '');
                    setEditSubView('pin');
                  }}
                  className="w-full min-h-[50px] px-4 rounded-2xl bg-white/[0.08] hover:bg-white/[0.14] text-white text-[15px] font-semibold flex items-center gap-3 text-left"
                >
                  <Lock className="w-5 h-5 text-[#2997FF]" />
                  {editingProfile.pin ? 'Alterar PIN' : 'Definir PIN'}
                </button>
                <button
                  type="button"
                  onClick={() => {
                    const nextKids = !editingProfile.isKidsMode;
                    updateProfile(editingProfile.id, (p) => ({ ...p, isKidsMode: nextKids }));
                    showToast(nextKids ? 'Modo infantil ATIVADO' : 'Modo infantil DESATIVADO');
                  }}
                  className="w-full min-h-[50px] px-4 rounded-2xl bg-white/[0.08] hover:bg-white/[0.14] text-white text-[15px] font-semibold flex items-center gap-3 text-left"
                >
                  <Baby className="w-5 h-5 text-[#2997FF]" />
                  {editingProfile.isKidsMode ? 'Desativar Modo Infantil' : 'Ativar Modo Infantil'}
                </button>
                <button
                  type="button"
                  onClick={() => setEditSubView('audio')}
                  className="w-full min-h-[50px] px-4 rounded-2xl bg-white/[0.08] hover:bg-white/[0.14] text-white text-[15px] font-semibold flex items-center justify-between text-left"
                >
                  <span className="flex items-center gap-3">
                    <Volume2 className="w-5 h-5 text-[#2997FF]" />
                    Idioma de Áudio
                  </span>
                  <span className="text-sm text-[#98989D]">{editingProfile.audioLanguage}</span>
                </button>
                <button
                  type="button"
                  onClick={() => setEditSubView('subtitle')}
                  className="w-full min-h-[50px] px-4 rounded-2xl bg-white/[0.08] hover:bg-white/[0.14] text-white text-[15px] font-semibold flex items-center justify-between text-left"
                >
                  <span className="flex items-center gap-3">
                    <Subtitles className="w-5 h-5 text-[#2997FF]" />
                    Idioma de Legendas
                  </span>
                  <span className="text-sm text-[#98989D]">{editingProfile.subtitleLanguage}</span>
                </button>
                <button
                  type="button"
                  onClick={() => setDeleteConfirm(editingProfile)}
                  className="w-full min-h-[50px] px-4 rounded-2xl bg-[#FF3B30]/15 hover:bg-[#FF3B30]/25 text-[#FF453A] text-[15px] font-semibold flex items-center gap-3 text-left"
                >
                  <Trash2 className="w-5 h-5" />
                  Excluir Perfil
                </button>
              </div>
            )}

            {editSubView === 'name' && (
              <div className="space-y-3">
                <input
                  type="text"
                  value={editInput}
                  onChange={(e) => setEditInput(e.target.value)}
                  placeholder="Nome do perfil"
                  className="w-full h-12 px-4 br-input text-base"
                />
                <div className="flex gap-2.5">
                  <button
                    type="button"
                    onClick={() => setEditSubView('menu')}
                    className="flex-1 h-12 rounded-2xl bg-white/10 text-base text-white"
                  >
                    Voltar
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      updateProfile(editingProfile.id, (p) => ({
                        ...p,
                        name: editInput.trim() || p.name,
                      }));
                      setEditSubView('menu');
                    }}
                    className="flex-1 h-12 rounded-2xl bg-[#E50914] text-base font-bold text-white"
                  >
                    Salvar
                  </button>
                </div>
              </div>
            )}

            {editSubView === 'avatar' && (
              <div className="space-y-3">
                <div className="grid grid-cols-4 sm:grid-cols-5 gap-2.5">
                  {avatarChoices.map((av, idx) => (
                    <button
                      key={`${av}-${idx}`}
                      type="button"
                      onClick={() => {
                        updateProfile(editingProfile.id, (p) => ({ ...p, avatarEmoji: av }));
                        showToast('Avatar atualizado!');
                        setEditSubView('menu');
                      }}
                      className={`rounded-xl flex items-center justify-center ${
                        editingProfile.avatarEmoji === av
                          ? 'ring-2 ring-white scale-105'
                          : 'opacity-80 hover:opacity-100'
                      }`}
                    >
                      <ProfileAvatarView
                        avatar={av}
                        colorIndex={editingProfile.colorIndex}
                        name={editingProfile.name}
                        size={58}
                        rounded="rounded-xl"
                      />
                    </button>
                  ))}
                </div>
                <button
                  type="button"
                  onClick={() => setEditSubView('menu')}
                  className="w-full h-12 rounded-2xl bg-white/10 text-base text-white"
                >
                  Voltar
                </button>
              </div>
            )}

            {editSubView === 'pin' && (
              <div className="space-y-3">
                <input
                  type="password"
                  inputMode="numeric"
                  maxLength={4}
                  value={editInput}
                  onChange={(e) => setEditInput(e.target.value.replace(/\D/g, '').slice(0, 4))}
                  placeholder="Digite 4 dígitos"
                  className="w-full h-14 br-input text-center text-3xl tracking-[0.4em]"
                />
                <div className="flex gap-2.5">
                  {editingProfile.pin && (
                    <button
                      type="button"
                      onClick={() => {
                        updateProfile(editingProfile.id, (p) => ({ ...p, pin: null }));
                        showToast('PIN removido!');
                        setEditSubView('menu');
                      }}
                      className="flex-1 h-12 rounded-2xl bg-white/10 text-base text-white"
                    >
                      Remover
                    </button>
                  )}
                  <button
                    type="button"
                    onClick={() => {
                      if (editInput.length !== 4) {
                        showToast('PIN deve ter 4 dígitos');
                        return;
                      }
                      updateProfile(editingProfile.id, (p) => ({ ...p, pin: editInput }));
                      showToast('PIN definido!');
                      setEditSubView('menu');
                    }}
                    className="flex-1 h-12 rounded-2xl bg-[#E50914] text-base font-bold text-white"
                  >
                    Salvar
                  </button>
                </div>
                <button
                  type="button"
                  onClick={() => setEditSubView('menu')}
                  className="w-full h-10 rounded-xl text-sm text-[#98989D] hover:text-white"
                >
                  Voltar
                </button>
              </div>
            )}

            {(editSubView === 'audio' || editSubView === 'subtitle') && (
              <div className="space-y-1.5">
                {SUPPORTED_LANGUAGES.map((lang) => {
                  const isActive =
                    editSubView === 'audio'
                      ? editingProfile.audioLanguage === lang.code
                      : editingProfile.subtitleLanguage === lang.code;
                  return (
                    <button
                      key={lang.code}
                      type="button"
                      onClick={() => {
                        updateProfile(editingProfile.id, (p) =>
                          editSubView === 'audio'
                            ? { ...p, audioLanguage: lang.code }
                            : { ...p, subtitleLanguage: lang.code },
                        );
                        showToast(`Idioma alterado para ${lang.label}`);
                        setEditSubView('menu');
                      }}
                      className={`w-full min-h-[46px] px-4 rounded-2xl text-[15px] flex items-center justify-between ${
                        isActive
                          ? 'bg-white text-black font-bold'
                          : 'bg-white/[0.08] text-white hover:bg-white/[0.14]'
                      }`}
                    >
                      <span>{lang.label}</span>
                      <span className="text-xs opacity-70">{lang.code}</span>
                    </button>
                  );
                })}
                <button
                  type="button"
                  onClick={() => setEditSubView('menu')}
                  className="w-full h-12 rounded-2xl bg-white/10 text-base text-white mt-2"
                >
                  Voltar
                </button>
              </div>
            )}
          </div>
        </div>
      )}

      {/* Confirmação de exclusão */}
      {deleteConfirm && (
        <div
          className="fixed inset-0 z-[60] bg-black/80 backdrop-blur-md flex items-center justify-center p-4"
          onClick={() => setDeleteConfirm(null)}
        >
          <div
            onClick={(e) => e.stopPropagation()}
            className="w-full max-w-xs liquid-glass-sheet rounded-[28px] p-6 space-y-4 animate-sheet-enter"
          >
            <h2 className="text-xl font-bold text-white">Excluir Perfil</h2>
            <p className="text-[15px] text-[#D1D1D6]">
              Tem certeza que deseja excluir {deleteConfirm.name}?
            </p>
            <div className="flex gap-2.5">
              <button
                type="button"
                onClick={() => setDeleteConfirm(null)}
                className="flex-1 h-12 rounded-2xl bg-white/10 text-base text-white"
              >
                Cancelar
              </button>
              <button
                type="button"
                onClick={() => handleDeleteProfile(deleteConfirm)}
                className="flex-1 h-12 rounded-2xl bg-[#FF3B30] text-base font-bold text-white"
              >
                Excluir
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
