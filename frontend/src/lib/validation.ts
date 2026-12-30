import { z } from 'zod';

const currentYear = new Date().getFullYear();
const currentMonth = new Date().getMonth() + 1;

export const estimateSchema = z
  .object({
    brand: z.string().min(1, 'Select a brand'),
    model: z.string().min(1, 'Select a model'),
    variantId: z.coerce.number().int().positive('Select a variant'),
    registrationYear: z.coerce
      .number()
      .int('Enter a valid year')
      .min(1990, 'Year must be 1990 or later')
      .max(currentYear, `Year cannot be after ${currentYear}`),
    registrationMonth: z
      .union([z.literal(''), z.coerce.number().int().min(1).max(12)])
      .optional(),
    cityId: z.coerce.number().int().positive('Select a city'),
    registrationState: z.string().min(1, 'Select registration state'),
    kmDriven: z.coerce
      .number()
      .int('Enter a whole number')
      .min(0, 'KM driven cannot be negative')
      .max(500000, 'KM driven cannot exceed 500,000'),
    owners: z.coerce.number().int().min(1, 'Select number of owners'),
    engineCondition: z.enum(['EXCELLENT', 'GOOD', 'AVERAGE', 'POOR']),
    exteriorCondition: z.enum(['EXCELLENT', 'GOOD', 'AVERAGE', 'POOR']),
    tyreCondition: z.enum(['NEW', 'GOOD', 'REPLACE']),
    batteryCondition: z.enum(['GOOD', 'AVERAGE', 'REPLACE']),
    serviceHistory: z.enum(['COMPLETE', 'PARTIAL', 'NONE']),
    accidentHistory: z.enum(['NONE', 'MINOR', 'MAJOR', 'UNKNOWN']),
    insuranceStatus: z.enum(['VALID', 'EXPIRED']),
    usageType: z.enum(['PERSONAL', 'COMMERCIAL']),
    modified: z.boolean(),
    rcAvailable: z.boolean(),
    loanWithoutNoc: z.boolean(),
  })
  .superRefine((data, ctx) => {
    const monthToCheck =
      data.registrationMonth === '' || data.registrationMonth === undefined
        ? 6
        : Number(data.registrationMonth);
    if (
      data.registrationYear === currentYear &&
      monthToCheck > currentMonth
    ) {
      ctx.addIssue({
        code: z.ZodIssueCode.custom,
        path: ['registrationMonth'],
        message: 'Registration date cannot be in the future',
      });
    }
  });

export type EstimateFormValues = z.infer<typeof estimateSchema>;
