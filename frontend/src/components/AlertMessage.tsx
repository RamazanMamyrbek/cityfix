interface AlertMessageProps {
  variant: 'error' | 'success' | 'info' | 'warning';
  message: string;
}

export function AlertMessage({ variant, message }: AlertMessageProps) {
  const role = variant === 'error' || variant === 'warning' ? 'alert' : 'status';
  return (
    <div className={`alert alert--${variant}`} role={role} aria-live={role === 'alert' ? 'assertive' : 'polite'}>
      {message}
    </div>
  );
}
