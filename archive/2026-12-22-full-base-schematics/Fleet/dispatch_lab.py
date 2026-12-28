"""Offline examples of dispatch policy. Standard library only. No I/O or Minecraft calls.
Run with python dispatch_lab.py. These are unit tests for proposed rules, not a dispatcher.
"""
from dataclasses import dataclass,replace
import unittest

@dataclass(frozen=True)
class Facts:
    approved:bool=False
    fresh:bool=False
    position_known:bool=False
    risk:str=''
    paused:bool=False
    pending:bool=False
    at_dock:bool=False
    saved_verified:bool=False
    dock_verified:bool=False
    terminal:bool=False
    stalled:bool=False
    detours:int=0
    return_path:bool=False
    fuel:int=0
    steps_home:int=0
    changed:bool=False
    lane_open:bool=False
    candidates:int=0
    required:int=0
    polished:int|None=None
    reserved:int=0
    remote:bool=False
    next_trip_steps:int=0

def decision(s):
    if s.risk:return 'isolate-zone'
    if not s.position_known:return 'locate-without-moving'
    if s.pending:return 'reconcile-order'
    if not s.at_dock:
        if not s.return_path or s.steps_home<=0 or s.fuel<=s.steps_home+400:return 'hold-for-recovery'
        if s.paused or not s.approved or not s.fresh:return 'stop-edits-verify-return'
        if s.stalled:return 'hold-for-recovery' if s.detours>=2 else 'request-new-air-route'
        return 'observe-active-job'
    if s.paused or not s.approved:return 'hold'
    if not s.terminal or not s.dock_verified or not s.saved_verified:return 'reconcile-return'
    if s.changed or not s.fresh:return 'refresh-and-revalidate'
    if s.candidates<=0:return 'wait-for-change'
    if s.required>0:
        if s.polished is None:return 'check-supply-link'
        if s.polished-s.reserved<s.required:return 'hold-material-look-for-dry-work'
    if s.next_trip_steps<=0 or s.fuel<=2*s.next_trip_steps+400:return 'check-route-or-fuel'
    if not s.lane_open:return 'wait-off-lane'
    if s.remote and s.candidates<90:return 'pool-nearby-work'
    return 'eligible-for-independent-validation'

class Trial(unittest.TestCase):
    def setUp(self):
        self.ready=Facts(approved=True,fresh=True,position_known=True,at_dock=True,terminal=True,dock_verified=True,
                         saved_verified=True,return_path=True,fuel=6000,steps_home=145,next_trip_steps=420,
                         candidates=175,lane_open=True,required=175,polished=275)
    def check(self,expected,**changes):self.assertEqual(expected,decision(replace(self.ready,**changes)))
    def test_no_default_dispatch(self):self.assertEqual('locate-without-moving',decision(Facts()))
    def test_scope(self):self.check('hold',approved=False)
    def test_missing_ack_even_at_dock(self):self.check('reconcile-order',pending=True)
    def test_changed_cell(self):self.check('refresh-and-revalidate',changed=True)
    def test_stale_world(self):self.check('refresh-and-revalidate',fresh=False)
    def test_empty(self):self.check('wait-for-change',candidates=0)
    def test_disconnected_me(self):self.check('check-supply-link',polished=None)
    def test_double_spend(self):self.check('hold-material-look-for-dry-work',reserved=101)
    def test_dry_alternative(self):self.check('eligible-for-independent-validation',required=0,polished=0)
    def test_hold_lane(self):self.check('wait-off-lane',lane_open=False)
    def test_dock_conflict(self):self.check('reconcile-return',dock_verified=False)
    def test_save_lag(self):self.check('reconcile-return',saved_verified=False)
    def test_unknown_position(self):self.check('locate-without-moving',position_known=False,at_dock=False)
    def test_pause_away(self):self.check('stop-edits-verify-return',paused=True,at_dock=False)
    def test_unsafe_return(self):self.check('hold-for-recovery',paused=True,at_dock=False,return_path=False)
    def test_fuel_at_margin(self):self.check('hold-for-recovery',at_dock=False,fuel=545)
    def test_temporary_jam(self):self.check('request-new-air-route',at_dock=False,stalled=True)
    def test_repeat_jam(self):self.check('hold-for-recovery',at_dock=False,stalled=True,detours=2)
    def test_water(self):self.check('isolate-zone',risk='water',at_dock=False)
    def test_partial(self):self.check('pool-nearby-work',remote=True,candidates=18,required=0)
    def test_short_local(self):self.check('eligible-for-independent-validation',remote=False,candidates=18,required=0)

if __name__=='__main__':unittest.main(verbosity=2)
