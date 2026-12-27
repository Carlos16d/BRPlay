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

  const avatarChoices = React.useMemo(() => {
    const imgs = avatars.map((a) => a.imageUrl).filter(Boolean);
    return [...imgs, ...PROFILE_EMOJI_AVATARS];
  }, [avatars]);

  const handleTileClick = (profile: UserProfile) => {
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
    onSelectProfile(profile);
  };

  const handlePinSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!pinTarget) return;
    if (pinValue === pinTarget.pin) {
      const chosen = pinTarget;
      setPinTarget(null);
      setPinValue('');
      onSelectProfile(chosen);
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

  return (
    <div className="min-h-screen w-full bg-[#121420] flex flex-col items-center justify-center px-6 py-12">
      <h1 className="text-[28px] font-normal text-white text-center mb-10 animate-fade-slide-up">
        Quem está assistindo?
      </h1>

      <div className="grid grid-cols-2 sm:grid-cols-2 md:grid-cols-4 gap-7 sm:gap-8 mb-10 max-w-2xl">
        {profiles.map((profile) => (
          <div key={profile.id} className="flex flex-col items-center">
            <div className="relative">
              <button
                type="button"
                onClick={() => handleTileClick(profile)}
                className="group focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-white rounded-lg transition-transform duration-150 hover:scale-[1.04] active:scale-[0.98]"
              >
                <ProfileAvatarView
                  avatar={profile.avatarEmoji}
                  colorIndex={profile.colorIndex}
                  name={profile.name}
                  size={112}
                  rounded="rounded-lg"
                />
                {isManaging && (
                  <div className="absolute inset-0 bg-black/45 rounded-lg flex items-center justify-center">
                    <Pencil className="w-6 h-6 text-white" />
                  </div>
                )}
              </button>

              {isManaging && (
                <button
                  type="button"
                  onClick={() => setDeleteConfirm(profile)}
                  aria-label={`Excluir ${profile.name}`}
                  className="absolute -top-2 -right-2 w-7 h-7 rounded-full bg-[#E50914] text-white flex items-center justify-center shadow-lg hover:bg-[#c80812] transition-colors"
                >
                  <X className="w-4 h-4" />
                </button>
              )}
            </div>

            <span className="mt-2.5 text-base text-white font-medium max-w-[120px] truncate">
              {profile.name}
            </span>

            {profile.pin && (
              <span className="mt-1 flex items-center gap-1 text-xs text-[#8E8E93]">
                <Lock className="w-3 h-3" />
                PIN
              </span>
            )}
            {profile.isKidsMode && (
              <span className="mt-0.5 text-[11px] text-[#7AA2F7]">Infantil</span>
            )}
          </div>
        ))}

        {profiles.length < 4 && !isManaging && (
          <div className="flex flex-col items-center">
            <button
              type="button"
              onClick={() => {
                setNewName('');
                setNewAvatar(avatars[0]?.imageUrl ?? '🍿');
                setCreateOpen(true);
              }}
              className="w-[112px] h-[112px] rounded-lg bg-[#1A1A2E] border-2 border-dashed border-[#3A3A3C] hover:border-white/60 flex items-center justify-center text-[#8E8E93] hover:text-white transition-colors"
              aria-label="Criar Perfil"
            >
              <Plus className="w-10 h-10" />
            </button>
            <span className="mt-2.5 text-sm text-[#8E8E93]">Criar</span>
          </div>
        )}
      </div>

      <button
        type="button"
        onClick={() => setIsManaging((prev) => !prev)}
        className="px-6 py-3 min-h-[44px] rounded-lg text-sm font-medium text-[#8E8E93] hover:text-white border border-white/15 hover:border-white/35 transition-colors"
      >
        {isManaging ? 'Concluído' : 'Gerenciar Perfis'}
      </button>

      {/* Dialog PIN */}
      {pinTarget && (
        <div
          className="fixed inset-0 z-50 bg-black/75 backdrop-blur-sm flex items-center justify-center p-4"
          onClick={() => setPinTarget(null)}
        >
          <form
            onSubmit={handlePinSubmit}
            onClick={(e) => e.stopPropagation()}
            className="w-full max-w-xs bg-[#0F111A] border border-white/10 rounded-2xl p-6 space-y-4"
          >
            <h2 className="text-lg font-bold text-white text-center">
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
              className="w-full h-12 br-input text-center text-2xl tracking-[0.4em]"
            />
            <div className="flex gap-2">
              <button
                type="button"
                onClick={() => setPinTarget(null)}
                className="flex-1 min-h-[42px] rounded-lg bg-white/10 text-sm text-white hover:bg-white/15"
              >
                Cancelar
              </button>
              <button
                type="submit"
                className="flex-1 min-h-[42px] rounded-lg bg-[#E50914] text-sm font-bold text-white hover:bg-[#c80812]"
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
          className="fixed inset-0 z-50 bg-black/75 backdrop-blur-sm flex items-center justify-center p-4"
          onClick={() => setCreateOpen(false)}
        >
          <form
            onSubmit={handleCreateProfile}
            onClick={(e) => e.stopPropagation()}
            className="w-full max-w-md max-h-[85vh] overflow-y-auto br-scrollbar bg-[#0F111A] border border-white/10 rounded-2xl p-6 space-y-4"
          >
            <h2 className="text-lg font-bold text-white">Criar Perfil</h2>
            <input
              type="text"
              value={newName}
              onChange={(e) => setNewName(e.target.value)}
              placeholder="Nome do perfil"
              className="w-full h-11 px-3.5 br-input text-sm"
            />
            <div>
              <p className="text-xs text-[#8E8E93] mb-2">Escolha um avatar:</p>
              <div className="grid grid-cols-4 sm:grid-cols-5 gap-2.5">
                {avatarChoices.map((av, idx) => (
                  <button
                    key={`${av}-${idx}`}
                    type="button"
                    onClick={() => setNewAvatar(av)}
                    className={`rounded-lg flex items-center justify-center transition-opacity ${
                      newAvatar === av
                        ? 'opacity-100 ring-2 ring-white'
                        : 'opacity-60 hover:opacity-90'
                    }`}
                  >
                    <ProfileAvatarView
                      avatar={av}
                      colorIndex={idx % PROFILE_COLORS.length}
                      name={newName || 'P'}
                      size={56}
                      rounded="rounded-lg"
                    />
                  </button>
                ))}
              </div>
            </div>
            <div className="flex gap-2 pt-2">
              <button
                type="button"
                onClick={() => setCreateOpen(false)}
                className="flex-1 min-h-[42px] rounded-lg bg-white/10 text-sm text-white hover:bg-white/15"
              >
                Cancelar
              </button>
              <button
                type="submit"
                className="flex-1 min-h-[42px] rounded-lg bg-[#E50914] text-sm font-bold text-white hover:bg-[#c80812]"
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
          className="fixed inset-0 z-50 bg-black/75 backdrop-blur-sm flex items-center justify-center p-4"
          onClick={() => setEditingProfile(null)}
        >
          <div
            onClick={(e) => e.stopPropagation()}
            className="w-full max-w-md max-h-[85vh] overflow-y-auto br-scrollbar bg-[#0F111A] border border-white/10 rounded-2xl p-6 space-y-3"
          >
            <div className="flex items-center justify-between mb-1">
              <h2 className="text-lg font-bold text-white truncate">{editingProfile.name}</h2>
              <button
                type="button"
                onClick={() => setEditingProfile(null)}
                aria-label="Fechar"
                className="w-9 h-9 rounded-full hover:bg-white/10 flex items-center justify-center text-[#8E8E93] hover:text-white"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            {editSubView === 'menu' && (
              <div className="space-y-1.5">
                <button
                  type="button"
                  onClick={() => {
                    setEditInput(editingProfile.name);
                    setEditSubView('name');
                  }}
                  className="w-full min-h-[46px] px-3.5 rounded-lg bg-[#1A1A2E] hover:bg-[#24283B] text-white text-sm flex items-center gap-3 text-left"
                >
                  <Pencil className="w-4 h-4 text-[#7AA2F7]" />
                  Editar Nome
                </button>
                <button
                  type="button"
                  onClick={() => setEditSubView('avatar')}
                  className="w-full min-h-[46px] px-3.5 rounded-lg bg-[#1A1A2E] hover:bg-[#24283B] text-white text-sm flex items-center gap-3 text-left"
                >
                  <Smile className="w-4 h-4 text-[#7AA2F7]" />
                  Trocar Avatar
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setEditInput(editingProfile.pin ?? '');
                    setEditSubView('pin');
                  }}
                  className="w-full min-h-[46px] px-3.5 rounded-lg bg-[#1A1A2E] hover:bg-[#24283B] text-white text-sm flex items-center gap-3 text-left"
                >
                  <Lock className="w-4 h-4 text-[#7AA2F7]" />
                  {editingProfile.pin ? 'Alterar PIN' : 'Definir PIN'}
                </button>
                <button
                  type="button"
                  onClick={() => {
                    const nextKids = !editingProfile.isKidsMode;
                    updateProfile(editingProfile.id, (p) => ({ ...p, isKidsMode: nextKids }));
                    showToast(nextKids ? 'Modo infantil ATIVADO' : 'Modo infantil DESATIVADO');
                  }}
                  className="w-full min-h-[46px] px-3.5 rounded-lg bg-[#1A1A2E] hover:bg-[#24283B] text-white text-sm flex items-center gap-3 text-left"
                >
                  <Baby className="w-4 h-4 text-[#7AA2F7]" />
                  {editingProfile.isKidsMode ? 'Desativar Modo Infantil' : 'Ativar Modo Infantil'}
                </button>
                <button
                  type="button"
                  onClick={() => setEditSubView('audio')}
                  className="w-full min-h-[46px] px-3.5 rounded-lg bg-[#1A1A2E] hover:bg-[#24283B] text-white text-sm flex items-center justify-between text-left"
                >
                  <span className="flex items-center gap-3">
                    <Volume2 className="w-4 h-4 text-[#7AA2F7]" />
                    Idioma de Áudio
                  </span>
                  <span className="text-xs text-[#8E8E93]">{editingProfile.audioLanguage}</span>
                </button>
                <button
                  type="button"
                  onClick={() => setEditSubView('subtitle')}
                  className="w-full min-h-[46px] px-3.5 rounded-lg bg-[#1A1A2E] hover:bg-[#24283B] text-white text-sm flex items-center justify-between text-left"
                >
                  <span className="flex items-center gap-3">
                    <Subtitles className="w-4 h-4 text-[#7AA2F7]" />
                    Idioma de Legendas
                  </span>
                  <span className="text-xs text-[#8E8E93]">{editingProfile.subtitleLanguage}</span>
                </button>
                <button
                  type="button"
                  onClick={() => setDeleteConfirm(editingProfile)}
                  className="w-full min-h-[46px] px-3.5 rounded-lg bg-[#E50914]/15 hover:bg-[#E50914]/25 text-[#ff6b72] text-sm flex items-center gap-3 text-left"
                >
                  <Trash2 className="w-4 h-4" />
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
                  className="w-full h-11 px-3.5 br-input text-sm"
                />
                <div className="flex gap-2">
                  <button
                    type="button"
                    onClick={() => setEditSubView('menu')}
                    className="flex-1 min-h-[42px] rounded-lg bg-white/10 text-sm text-white"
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
                    className="flex-1 min-h-[42px] rounded-lg bg-[#E50914] text-sm font-bold text-white"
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
                      className={`rounded-lg flex items-center justify-center ${
                        editingProfile.avatarEmoji === av ? 'ring-2 ring-white' : 'opacity-80 hover:opacity-100'
                      }`}
                    >
                      <ProfileAvatarView
                        avatar={av}
                        colorIndex={editingProfile.colorIndex}
                        name={editingProfile.name}
                        size={56}
                        rounded="rounded-lg"
                      />
                    </button>
                  ))}
                </div>
                <button
                  type="button"
                  onClick={() => setEditSubView('menu')}
                  className="w-full min-h-[42px] rounded-lg bg-white/10 text-sm text-white"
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
                  className="w-full h-12 br-input text-center text-2xl tracking-[0.4em]"
                />
                <div className="flex gap-2">
                  {editingProfile.pin && (
                    <button
                      type="button"
                      onClick={() => {
                        updateProfile(editingProfile.id, (p) => ({ ...p, pin: null }));
                        showToast('PIN removido!');
                        setEditSubView('menu');
                      }}
                      className="flex-1 min-h-[42px] rounded-lg bg-white/10 text-sm text-white"
                    >
                      Remover PIN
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
                    className="flex-1 min-h-[42px] rounded-lg bg-[#E50914] text-sm font-bold text-white"
                  >
                    Salvar
                  </button>
                </div>
                <button
                  type="button"
                  onClick={() => setEditSubView('menu')}
                  className="w-full min-h-[40px] rounded-lg text-xs text-[#8E8E93] hover:text-white"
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
                            : { ...p, subtitleLanguage: lang.code }
                        );
                        showToast(`Idioma alterado para ${lang.label}`);
                        setEditSubView('menu');
                      }}
                      className={`w-full min-h-[42px] px-3.5 rounded-lg text-sm flex items-center justify-between ${
                        isActive
                          ? 'bg-white text-black font-bold'
                          : 'bg-[#1A1A2E] text-white hover:bg-[#24283B]'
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
                  className="w-full min-h-[42px] rounded-lg bg-white/10 text-sm text-white mt-2"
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
          className="fixed inset-0 z-[60] bg-black/80 backdrop-blur-sm flex items-center justify-center p-4"
          onClick={() => setDeleteConfirm(null)}
        >
          <div
            onClick={(e) => e.stopPropagation()}
            className="w-full max-w-xs bg-[#0F111A] border border-white/10 rounded-2xl p-6 space-y-4"
          >
            <h2 className="text-lg font-bold text-white">Excluir Perfil</h2>
            <p className="text-sm text-[#B0B0B0]">
              Tem certeza que deseja excluir {deleteConfirm.name}?
            </p>
            <div className="flex gap-2">
              <button
                type="button"
                onClick={() => setDeleteConfirm(null)}
                className="flex-1 min-h-[42px] rounded-lg bg-white/10 text-sm text-white"
              >
                Cancelar
              </button>
              <button
                type="button"
                onClick={() => handleDeleteProfile(deleteConfirm)}
                className="flex-1 min-h-[42px] rounded-lg bg-[#E50914] text-sm font-bold text-white"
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
