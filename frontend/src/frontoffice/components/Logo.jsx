// Logo SweetSpace : pictogramme (maison et cœur) et nom de l'agence.
function Logo({ clair = false }) {
  return (
    <span className={clair ? 'ss-logo ss-logo-clair' : 'ss-logo'}>
      <svg viewBox="0 0 40 40" width="40" height="40" aria-hidden="true" focusable="false">
        <rect width="40" height="40" rx="10" className="ss-logo-fond" />
        <path d="M9 19.5L20 10l11 9.5V30a1.5 1.5 0 0 1-1.5 1.5h-19A1.5 1.5 0 0 1 9 30z" fill="none" stroke="#fff" strokeWidth="2.4" strokeLinejoin="round" />
        <path d="M20 27.5s-5-3-5-6.2a2.6 2.6 0 0 1 5-1.1 2.6 2.6 0 0 1 5 1.1c0 3.2-5 6.2-5 6.2z" fill="#fff" />
      </svg>
      <span className="ss-logo-texte">Sweet<em>Space</em></span>
    </span>
  )
}

export default Logo
