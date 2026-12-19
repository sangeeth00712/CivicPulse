import { useEffect } from 'react';
import { useMap } from 'react-leaflet';

import { drawHeat } from './drawHeat';

export default function HeatLayer({ points }) {
  const map = useMap();
  useEffect(() => {
    const canvas = document.createElement('canvas');
    canvas.setAttribute('aria-hidden', 'true');
    canvas.style.cssText = 'position:absolute;inset:0;pointer-events:none;z-index:450';
    map.getContainer().appendChild(canvas);
    function hide() { canvas.hidden = true; }
    function render() {
      drawHeat(canvas, map, points);
      canvas.hidden = false;
    }
    map.on('movestart', hide);
    map.on('moveend resize', render);
    render();
    return () => {
      map.off('movestart', hide);
      map.off('moveend resize', render);
      canvas.remove();
    };
  }, [map, points]);
  return null;
}
