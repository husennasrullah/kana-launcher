import { ConfigService } from '@nestjs/config';
import { SumopodService } from './sumopod.service';

describe('SumoPod payment routing', () => {
  afterEach(() => jest.restoreAllMocks());

  it.each([
    [undefined, 'api-pay-sandbox.sumopod.com'],
    ['false', 'api-pay-sandbox.sumopod.com'],
    ['true', 'api-pay.sumopod.com'],
  ])('uses the configured gateway when production is %s', async (production, host) => {
    const config = new ConfigService({
      SUMOPOD_API_KEY: 'test-only',
      SUMOPOD_IS_PRODUCTION: production,
      SUMOPOD_PAYMENT_METHOD: 'QRIS',
    });
    const request = jest.spyOn(global, 'fetch').mockResolvedValue(
      Response.json({ payment_id: 'id', payment_link_url: 'https://example.invalid/test' }),
    );
    await new SumopodService(config).createPayment('order', 29000);
    const [url, options] = request.mock.calls[0];
    expect(url).toBe(`https://${host}/api/v1/payments`);
    expect(JSON.parse(String(options?.body))).toMatchObject({
      order_id: 'order',
      currency: 'IDR',
      amount: 29000,
      payment_method_type_code: 'QRIS',
    });
  });
});
