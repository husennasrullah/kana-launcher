import { ConflictException, ServiceUnavailableException } from '@nestjs/common';
import { AuthUser } from '../auth/auth.types';
import { SubscriptionsService } from './subscriptions.service';

const parent: AuthUser = { id: 'u1', name: 'Test', email: 'test@example.org', subscriptionTier: 'FREE' };

function setup() {
  const subscriptionPrice = { findUnique: jest.fn().mockResolvedValue({ price: 19900 }) };
  const subscription = {
    create: jest.fn().mockResolvedValue({ id: 's1' }),
    update: jest.fn(),
    findUnique: jest.fn().mockResolvedValue({ id: 's1', userId: 'u1', plan: 'PREMIUM', amount: 15000 }),
  };
  const prisma = { subscriptionPrice, subscription, $transaction: jest.fn().mockResolvedValue(true) };
  const gateway = {
    createPayment: jest.fn().mockResolvedValue({ paymentId: 'p1', paymentUrl: 'https://example.org' }),
    isValidWebhook: jest.fn().mockReturnValue(true),
  };
  const service = new SubscriptionsService(prisma as never, gateway as never);
  return { prisma, gateway, service };
}

describe('Harga paket', () => {
  it('menyimpan dan menagih nominal DB yang sama, termasuk untuk klien lama', async () => {
    const { prisma, gateway, service } = setup();
    const order = await service.createTransaction(parent, 'PREMIUM');
    expect(order.amount).toBe(19900);
    expect(prisma.subscription.create.mock.calls[0][0].data.amount).toBe(19900);
    expect(gateway.createPayment).toHaveBeenCalledWith(order.orderId, 19900);
  });

  it('tidak memesan jika harga sudah berubah atau hilang', async () => {
    const { prisma, gateway, service } = setup();
    await expect(service.createTransaction(parent, 'PREMIUM', 15000)).rejects.toThrow(ConflictException);
    prisma.subscriptionPrice.findUnique.mockResolvedValue(null);
    await expect(service.createTransaction(parent, 'PREMIUM')).rejects.toThrow(ServiceUnavailableException);
    expect(prisma.subscription.create).not.toHaveBeenCalled();
    expect(gateway.createPayment).not.toHaveBeenCalled();
  });

  it('memverifikasi nominal pesanan lama meski harga saat ini berbeda', async () => {
    const { service, prisma } = setup();
    const notify = (amount: number) => service.handleWebhook({}, Buffer.alloc(0), {
      event_type: 'payment.completed', data: { order_id: 'old', amount },
    });
    await expect(notify(19900)).resolves.toEqual({ handled: false });
    await expect(notify(15000)).resolves.toEqual({ handled: true, activated: true });
    expect(prisma.$transaction).toHaveBeenCalledTimes(1);
    expect(prisma.subscriptionPrice.findUnique).not.toHaveBeenCalled();
  });
});
