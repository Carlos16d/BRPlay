import React from 'react';
import { Eye, EyeOff } from 'lucide-react';

interface LoginViewProps {
  onLoginSuccess: () => void;
  showToast: (msg: string) => void;
}

export const LoginView: React.FC<LoginViewProps> = ({ onLoginSuccess, showToast }) => {
  const [email, setEmail] = React.useState('user@brplay.com');
  const [password, setPassword] = React.useState('123456');
  const [showPassword, setShowPassword] = React.useState(false);
  const [error, setError] = React.useState('');
  const [submitting, setSubmitting] = React.useState(false);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const trimmedEmail = email.trim();
    const trimmedPass = password.trim();

    if (!trimmedEmail) {
      setError('Digite seu email');
      return;
    }
    if (!trimmedPass) {
      setError('Digite sua senha');
      return;
    }
    if (trimmedPass.length < 4) {
      setError('Senha muito curta');
      return;
    }

    setError('');
    setSubmitting(true);
    window.setTimeout(() => {
      onLoginSuccess();
    }, 240);
  };

  return (
    <div className="relative min-h-screen w-full bg-black flex flex-col items-center justify-center px-6 py-12 safe-top overflow-hidden">
      {/* Subtle cinematic ambient red glow */}
      <div
        aria-hidden="true"
        className="pointer-events-none absolute top-[-10%] left-1/2 -translate-x-1/2 w-[520px] h-[520px] rounded-full opacity-25 blur-[110px]"
        style={{ background: 'radial-gradient(circle, #E50914 0%, transparent 70%)' }}
      />

      <div className="relative z-10 w-full max-w-sm flex flex-col items-center animate-sheet-enter">
        <div
          className="text-[52px] leading-none font-extrabold text-[#E50914] tracking-[-0.04em] mb-3 select-none drop-shadow-[0_0_24px_rgba(229,9,20,0.45)]"
          aria-label="BRPlay"
        >
          BRPlay
        </div>
        <p className="text-[15px] font-semibold text-[#98989D] tracking-wide mb-10">
          Entre para continuar assistindo
        </p>

        <form onSubmit={handleSubmit} className="w-full space-y-3.5" noValidate>
          <input
            type="email"
            value={email}
            onChange={(e) => {
              setEmail(e.target.value);
              if (error) setError('');
            }}
            placeholder="Email"
            autoComplete="email"
            className="w-full h-[54px] px-4 br-input text-white placeholder-[#8E8E93] text-[16px] font-medium"
          />

          <div className="relative">
            <input
              type={showPassword ? 'text' : 'password'}
              value={password}
              onChange={(e) => {
                setPassword(e.target.value);
                if (error) setError('');
              }}
              placeholder="Senha"
              autoComplete="current-password"
              className="w-full h-[54px] pl-4 pr-14 br-input text-white placeholder-[#8E8E93] text-[16px] font-medium"
            />
            <button
              type="button"
              onClick={() => setShowPassword((prev) => !prev)}
              aria-label={showPassword ? 'Ocultar senha' : 'Mostrar senha'}
              className="absolute right-1.5 top-1/2 -translate-y-1/2 w-11 h-11 rounded-full flex items-center justify-center text-[#98989D] hover:text-white transition-colors"
            >
              {showPassword ? <Eye className="w-5 h-5" /> : <EyeOff className="w-5 h-5" />}
            </button>
          </div>

          {error && (
            <p className="text-[14px] font-semibold text-[#FF453A] px-1" role="alert">
              {error}
            </p>
          )}

          <button
            type="submit"
            disabled={submitting}
            className="w-full h-[54px] mt-3 rounded-2xl bg-[#E50914] hover:bg-[#d10812] active:scale-[0.98] disabled:opacity-70 text-white font-bold text-[17px] shadow-[0_8px_24px_rgba(229,9,20,0.35)] transition-all"
          >
            {submitting ? 'Entrando...' : 'Entrar'}
          </button>
        </form>

        <button
          type="button"
          onClick={() => showToast('Criação de conta em breve')}
          className="mt-6 px-4 py-2 text-[15px] font-semibold text-[#D1D1D6] hover:text-white transition-colors"
        >
          Criar Conta
        </button>

        <button
          type="button"
          onClick={() => showToast('Recuperação de senha em breve')}
          className="mt-1 px-4 py-2 text-[15px] font-medium text-[#98989D] hover:text-white transition-colors"
        >
          Esqueceu a senha?
        </button>

        <p className="mt-10 text-xs font-medium text-[#636366]">BRPlay v1.0</p>
      </div>
    </div>
  );
};
