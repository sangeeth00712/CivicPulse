import { it, expect } from 'vitest';
import { availableActions } from './WorkflowActions';

it('offers verification before assignment', () => {
  expect(availableActions('ADMIN', {status:'SUBMITTED'})).toEqual(['VERIFY','REJECT']);
  expect(availableActions('ADMIN', {status:'REOPENED'})).toEqual(['ASSIGN']);
});
it('restricts repair actions to workers', () => {
  expect(availableActions('WORKER', {status:'IN_PROGRESS'})).toEqual(['RESOLVE']);
  expect(availableActions('CITIZEN', {status:'IN_PROGRESS'})).toEqual([]);
});
it('reserves confirmation of citizen reports for the reporter', () => {
  const report = {status:'RESOLVED', hasReporter:true};
  expect(availableActions('CITIZEN', report)).toEqual(['CLOSE','REOPEN']);
  expect(availableActions('ADMIN', report)).toEqual([]);
  expect(availableActions('CITIZEN', {...report, synthetic:true})).toEqual([]);
});
