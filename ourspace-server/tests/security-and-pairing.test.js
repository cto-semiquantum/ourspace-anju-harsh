'use strict';

const fs = require('fs');
const os = require('os');
const path = require('path');
const mongoose = require('mongoose');
const request = require('supertest');
const { MongoMemoryServer } = require('mongodb-memory-server');
const { createApp } = require('../src/app');

const TOKENS = {
  'token-anju': { uid: 'uid-anju', email: 'anju@example.com', name: 'Anju' },
  'token-harsh': { uid: 'uid-harsh', email: 'harsh@example.com', name: 'Harsh' },
  'token-intruder': { uid: 'uid-intruder', email: 'intruder@example.com', name: 'Intruder' },
};

jest.setTimeout(120000);

describe('OurSpace Backend Security, Pairing & Gallery', () => {
  let mongoServer;
  let app;
  let uploadDir;

  beforeAll(async () => {
    mongoServer = await MongoMemoryServer.create();
    await mongoose.connect(mongoServer.getUri());
    uploadDir = fs.mkdtempSync(path.join(os.tmpdir(), 'ourspace-test-uploads-'));

    const created = createApp({
      uploadDir,
      verifyToken: async (token) => {
        const user = TOKENS[token];
        if (!user) throw new Error('Invalid token');
        return user;
      },
    });
    app = created.app;
  });

  afterAll(async () => {
    await mongoose.disconnect();
    if (mongoServer) await mongoServer.stop();
    if (uploadDir) fs.rmSync(uploadDir, { recursive: true, force: true });
  });

  test('rejects unauthenticated requests with 401', async () => {
    const res1 = await request(app).get('/api/users/me');
    expect(res1.status).toBe(401);

    const res2 = await request(app).get('/api/photos');
    expect(res2.status).toBe(401);
  });

  test('enforces 8-char pairing, private gallery access, and upload/favourite/delete rules', async () => {
    // 1. Register profiles
    const anjuProfile = await request(app)
      .post('/api/users/me')
      .set('Authorization', 'Bearer token-anju')
      .send({ displayName: 'Anju' });
    expect(anjuProfile.status).toBe(200);

    const harshProfile = await request(app)
      .post('/api/users/me')
      .set('Authorization', 'Bearer token-harsh')
      .send({ displayName: 'Harsh' });
    expect(harshProfile.status).toBe(200);

    const intruderProfile = await request(app)
      .post('/api/users/me')
      .set('Authorization', 'Bearer token-intruder')
      .send({ displayName: 'Intruder' });
    expect(intruderProfile.status).toBe(200);

    // 2. Unpaired user cannot access gallery
    const unpairedGallery = await request(app)
      .get('/api/photos')
      .set('Authorization', 'Bearer token-anju');
    expect(unpairedGallery.status).toBe(403);

    // 3. Anju creates 8-char invite code
    const createInvite = await request(app)
      .post('/api/pairing/create')
      .set('Authorization', 'Bearer token-anju');
    expect(createInvite.status).toBe(201);
    const inviteCode = createInvite.body.couple.inviteCode;
    expect(inviteCode).toMatch(/^[A-Z0-9]{8}$/);

    // 4. Anju cannot redeem her own code
    const selfRedeem = await request(app)
      .post('/api/pairing/redeem')
      .set('Authorization', 'Bearer token-anju')
      .send({ inviteCode });
    expect(selfRedeem.status).toBe(409);

    // 5. Harsh redeems Anju's code
    const harshRedeem = await request(app)
      .post('/api/pairing/redeem')
      .set('Authorization', 'Bearer token-harsh')
      .send({ inviteCode });
    expect(harshRedeem.status).toBe(200);
    expect(harshRedeem.body.couple.memberUids).toEqual(['uid-anju', 'uid-harsh']);

    // 6. Intruder cannot reuse the invite code
    const intruderRedeem = await request(app)
      .post('/api/pairing/redeem')
      .set('Authorization', 'Bearer token-intruder')
      .send({ inviteCode });
    expect(intruderRedeem.status).toBe(404);

    // 7. Anju uploads a valid PNG image
    const tinyPng = Buffer.from(
      'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+ip1sAAAAASUVORK5CYII=',
      'base64'
    );
    const uploadRes = await request(app)
      .post('/api/photos')
      .set('Authorization', 'Bearer token-anju')
      .field('caption', 'First sunset together')
      .attach('image', tinyPng, { filename: 'sunset.png', contentType: 'image/png' });
    expect(uploadRes.status).toBe(201);
    const photoId = uploadRes.body.photo.id;
    expect(uploadRes.body.photo.uploaderName).toBe('Anju');

    // 8. Harsh can list and view the image
    const listRes = await request(app)
      .get('/api/photos')
      .set('Authorization', 'Bearer token-harsh');
    expect(listRes.status).toBe(200);
    expect(listRes.body.photos).toHaveLength(1);

    const imgRes = await request(app)
      .get(`/api/photos/${photoId}/image`)
      .set('Authorization', 'Bearer token-harsh');
    expect(imgRes.status).toBe(200);
    expect(imgRes.headers['content-type']).toContain('image/png');

    // 9. Intruder is blocked from listing and viewing the image
    const intruderList = await request(app)
      .get('/api/photos')
      .set('Authorization', 'Bearer token-intruder');
    expect(intruderList.status).toBe(403);

    const intruderImg = await request(app)
      .get(`/api/photos/${photoId}/image`)
      .set('Authorization', 'Bearer token-intruder');
    expect(intruderImg.status).toBe(403);

    // 10. Harsh can favourite the photo, but cannot delete Anju's photo
    const favRes = await request(app)
      .patch(`/api/photos/${photoId}/favourite`)
      .set('Authorization', 'Bearer token-harsh')
      .send({ isFavourite: true });
    expect(favRes.status).toBe(200);
    expect(favRes.body.photo.isFavourite).toBe(true);

    const harshDelete = await request(app)
      .delete(`/api/photos/${photoId}`)
      .set('Authorization', 'Bearer token-harsh');
    expect(harshDelete.status).toBe(403);

    // 11. Anju can delete her own photo
    const anjuDelete = await request(app)
      .delete(`/api/photos/${photoId}`)
      .set('Authorization', 'Bearer token-anju');
    expect(anjuDelete.status).toBe(200);
    expect(anjuDelete.body.deleted).toBe(true);
  });
});
