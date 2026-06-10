import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { map, Observable } from 'rxjs';

interface NominatimReverseResponse {
  display_name?: string;
}

@Injectable({
  providedIn: 'root',
})
export class LocationLookupService {
  private readonly reverseUrl = 'https://nominatim.openstreetmap.org/reverse';

  constructor(private http: HttpClient) {}

  layDiaChiGanDung(viDo: number, kinhDo: number): Observable<string> {
    const params = new HttpParams()
      .set('format', 'jsonv2')
      .set('lat', String(viDo))
      .set('lon', String(kinhDo))
      .set('zoom', '18')
      .set('addressdetails', '1')
      .set('accept-language', 'vi');

    return this.http
      .get<NominatimReverseResponse>(this.reverseUrl, { params })
      .pipe(map((response) => response.display_name?.trim() || 'Vị trí của tôi'));
  }
}
