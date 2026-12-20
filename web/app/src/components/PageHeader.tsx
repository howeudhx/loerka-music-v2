
/** The page title row (report §1, `.header-nav`). */
export function PageHeader({ title, className = '' }: { title: string; className?: string }) {
  return (
    <div className={`mx-(--body-gutter) pt-8 ${className}`}>
      <h1 className="type-header-emphasized">{title}</h1>
    </div>
  );
}
