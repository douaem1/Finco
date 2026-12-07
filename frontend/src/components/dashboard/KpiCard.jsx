import { formatMAD, formatPct } from '../../utils/format';
import Icone from '../Icone';

const FORMAT_NOMBRE = new Intl.NumberFormat('fr-FR', { maximumFractionDigits: 0 });

export default function KpiCard({
  label, caption, icon, kpi, tone = 'neutral', format = 'currency', showVariation = true,
}) {
  const variation = Number(kpi?.variationPct || 0);
  const favorable = tone === 'negative' ? variation <= 0 : variation >= 0;
  const valeur = format === 'number' ? FORMAT_NOMBRE.format(Number(kpi?.value) || 0) : formatMAD(kpi?.value);
  return (
    <article className={`dashboard-kpi dashboard-kpi-${tone}`}>
      <div className="dashboard-kpi-head">
        <p className="dashboard-kpi-label">{label}</p>
        {icon && <span className="dashboard-kpi-icon"><Icone nom={icon} taille={19} /></span>}
      </div>
      <strong>{valeur}</strong>
      {caption
        ? <span className="dashboard-kpi-caption">{caption}</span>
        : showVariation && (
          <span className={favorable ? 'trend-favorable' : 'trend-defavorable'}>
            {variation >= 0 ? '↑' : '↓'} {formatPct(Math.abs(variation))} vs période précédente
          </span>
        )}
    </article>
  );
}