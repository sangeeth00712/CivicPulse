import HeatLayer from './HeatLayer';
import { useEffect } from 'react';
import { MapContainer, TileLayer, Marker, Popup, useMap, useMapEvents } from 'react-leaflet';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';
import markerIcon2x from 'leaflet/dist/images/marker-icon-2x.png';
import markerIcon from 'leaflet/dist/images/marker-icon.png';
import markerShadow from 'leaflet/dist/images/marker-shadow.png';
import { StatusBadge, PriorityBadge } from '../../components/StatusBadge';

delete L.Icon.Default.prototype._getIconUrl;
L.Icon.Default.mergeOptions({
  iconRetinaUrl: markerIcon2x,
  iconUrl: markerIcon,
  shadowUrl: markerShadow,
});

function MapRecenter({ center }) {
  const map = useMap();
  useEffect(() => {
    if (center && Array.isArray(center) && center.length === 2) {
      map.setView(center, map.getZoom());
    }
  }, [center, map]);
  return null;
}

function LocationClickHandler({ onPickLocation }) {
  useMapEvents({
    click(e) {
      if (onPickLocation) {
        onPickLocation(
          Number(e.latlng.lat.toFixed(7)),
          Number(e.latlng.lng.toFixed(7))
        );
      }
    },
  });
  return null;
}

export default function IssueMap({
  center = [18.0072, 79.5584],
  zoom = 13,
  selectedPosition = null,
  onPickLocation = null,
  markers = [],
  heatPoints = null,
  heightClass = 'h-72',
  onSelectMarker = null,
}) {
  return (
    <div className={`w-full rounded-xl overflow-hidden border border-slate-200 ${heightClass}`}>
      <MapContainer center={center} zoom={zoom} className="h-full w-full z-0">
        <TileLayer
          attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
          url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
        />
        <MapRecenter center={center} />
        {heatPoints && <HeatLayer points={heatPoints} />}
        {onPickLocation && <LocationClickHandler onPickLocation={onPickLocation} />}

        {selectedPosition && (
          <Marker position={selectedPosition}>
            <Popup>
              <div className="text-xs">
                <p className="font-semibold text-navy">Selected Incident Location</p>
                <p className="text-muted">
                  {selectedPosition[0]}, {selectedPosition[1]}
                </p>
              </div>
            </Popup>
          </Marker>
        )}

        {markers.map((m) => (
          <Marker key={m.id} position={[Number(m.latitude), Number(m.longitude)]}>
            <Popup>
              <div className="text-xs space-y-1 min-w-[180px]">
                <div className="flex items-center justify-between gap-2">
                  <span className="font-mono font-semibold text-navy">{m.trackingId}</span>
                  {m.synthetic && (
                    <span className="px-1.5 py-0.5 rounded bg-amber-100 text-amber-800 text-[10px] font-semibold">
                      SYNTHETIC
                    </span>
                  )}
                </div>
                <p className="font-medium text-navy">{m.title}</p>
                <p className="text-muted">
                  {m.categoryName} • {m.areaName}
                </p>
                <p className="text-muted">Dept: {m.departmentName}</p>
                <div className="flex items-center gap-1.5 pt-1">
                  <StatusBadge status={m.status} />
                  <PriorityBadge priority={m.priorityLevel} />
                </div>
                {onSelectMarker && (
                  <button
                    type="button"
                    onClick={() => onSelectMarker(m.id)}
                    className="mt-1.5 text-teal font-medium hover:underline block"
                  >
                    View details
                  </button>
                )}
              </div>
            </Popup>
          </Marker>
        ))}
      </MapContainer>
    </div>
  );
}
