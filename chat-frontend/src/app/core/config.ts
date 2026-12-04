import { environment } from '../../environments/environment';

// ng serve -> localhost backend, ng build -> the Render backend
export const API_URL = environment.apiUrl;
export const WS_URL = environment.wsUrl;
