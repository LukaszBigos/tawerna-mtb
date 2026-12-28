import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
} from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { CreateLocationRequest, Location, PlaceType } from '../../shared/models/location.model';
import { AdminAuthService } from './admin-auth.service';
import { LocationService } from './location.service';

describe('LocationService', () => {
  let service: LocationService;
  let adminAuthService: AdminAuthService;
  let httpTestingController: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });

    service = TestBed.inject(LocationService);
    adminAuthService = TestBed.inject(AdminAuthService);
    httpTestingController = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpTestingController.verify();
  });

  it('fetches a CSRF token before creating a location and sends it with admin credentials', () => {
    const request: CreateLocationRequest = {
      name: 'Test spot',
      description: 'A test location',
      latitude: 49,
      longitude: 20,
      type: PlaceType.BIKE_PARK,
    };
    const createdLocation: Location = {
      id: 1,
      ...request,
      youtubeVideoUrl: null,
      imageUrl: null,
      websiteUrl: null,
      trails: [],
    };
    let response: Location | undefined;

    adminAuthService.login('admin', 'test-password').subscribe();
    httpTestingController
      .expectOne('http://localhost:8080/api/v1/auth/admin-check')
      .flush({ authenticated: true });

    service.createLocation(request).subscribe((location) => (response = location));

    const csrfRequest = httpTestingController.expectOne('http://localhost:8080/api/v1/csrf');
    expect(csrfRequest.request.method).toBe('GET');
    expect(csrfRequest.request.withCredentials).toBe(true);
    csrfRequest.flush({ token: 'test-csrf-token' });

    const createRequest = httpTestingController.expectOne('http://localhost:8080/api/v1/locations');
    expect(createRequest.request.method).toBe('POST');
    expect(createRequest.request.withCredentials).toBe(true);
    expect(createRequest.request.headers.get('X-CSRF-TOKEN')).toBe('test-csrf-token');
    expect(createRequest.request.headers.get('Authorization')).toBe(
      `Basic ${btoa('admin:test-password')}`,
    );
    expect(createRequest.request.body).toEqual(request);
    createRequest.flush(createdLocation);

    expect(response).toEqual(createdLocation);
    expect(service.locations()).toEqual([createdLocation]);
  });

  it('does not send a create request if fetching the CSRF token fails', () => {
    let requestFailed = false;

    service.createLocation({
      name: 'Test spot',
      description: 'A test location',
      latitude: 49,
      longitude: 20,
      type: PlaceType.BIKE_PARK,
    }).subscribe({
      error: () => (requestFailed = true),
    });

    httpTestingController
      .expectOne('http://localhost:8080/api/v1/csrf')
      .flush('Unavailable', { status: 503, statusText: 'Service Unavailable' });

    httpTestingController.expectNone('http://localhost:8080/api/v1/locations');
    expect(requestFailed).toBe(true);
  });
});
