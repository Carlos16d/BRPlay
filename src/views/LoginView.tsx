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
    }, 220);
  };

  return (
    <div className="min-h-screen w-full bg-[#121420] flex flex-col items-center justify-center p-8">
      <div className="w-full max-w-sm flex flex-col items-center animate-fade-slide-up">
        <div
          className="text-[84px] leading-none font-bold text-[#E50914] tracking-[-0.08em] mb-12 select-none"
          aria-label="BRPlay"
        >
          N
        </div>

        <form onSubmit={handleSubmit} className="w-full space-y-3" noValidate>
          <div>
            <input
              type="email"
              value={email}
              onChange={(e) => {
                setEmail(e.target.value);
                if (error) setError('');
              }}
              placeholder="Email"
              autoComplete="email"
              className="w-full h-[52px] px-4 br-input text-white placeholder-[#8E8E93] text-[15px]"
            />
          </div>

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
              className="w-full h-[52px] pl-4 pr-12 br-input text-white placeholder-[#8E8E93] text-[15px]"
            />
            <button
              type="button"
              onClick={() => setShowPassword((prev) => !prev)}
              aria-label={showPassword ? 'Ocultar senha' : 'Mostrar senha'}
              className="absolute right-1 top-1/2 -translate-y-1/2 w-11 h-11 flex items-center justify-center text-[#8E8E93] hover:text-white transition-colors"
            >
              {showPassword ? <Eye className="w-5 h-5" /> : <EyeOff className="w-5 h-5" />}
            </button>
          </div>

          {error && (
            <p className="text-xs font-medium text-[#E50914] px-1" role="alert">
              {error}
            </p>
          )}

          <button
            type="submit"
            disabled={submitting}
            className="w-full h-[52px] mt-2 rounded-lg bg-[#E50914] hover:bg-[#c80812] disabled:opacity-70 text-white font-bold text-base transition-colors"
          >
            {submitting ? 'Entrando...' : 'Entrar'}
          </button>
        </form>

        <button
          type="button"
          onClick={() => showToast('Criação de conta em breve')}
          className="mt-5 px-3 py-2 text-sm text-[#8E8E93] hover:text-white transition-colors"
        >
          Criar Conta
        </button>

        <button
          type="button"
          onClick={() => showToast('Recuperação de senha em breve')}
          className="mt-1 px-3 py-2 text-sm text-[#8E8E93] hover:text-white transition-colors"
        >
          Esqueceu a senha?
        </button>

        <p className="mt-10 text-xs text-[#565F89]">BRPlay v1.0</p>
      </div>
    </div>
  );
};
