import { Shield, User } from "lucide-react";
import { Button } from "../../components/ui/button";
import { Card } from "../../components/ui/card";
import { DemoAccountKey } from "./accounts";

interface AccountSwitcherProps {
  activeAccount: DemoAccountKey;
  onChange: (next: DemoAccountKey) => void;
}

export function AccountSwitcher({ activeAccount, onChange }: AccountSwitcherProps) {
  return (
    <Card className="flex flex-col gap-3 md:flex-row md:items-center md:justify-between">
      <div>
        <p className="text-xs uppercase tracking-[0.2em] text-slate-500">Demo Auth</p>
        <h2 className="text-lg font-semibold text-ink">Account Switcher</h2>
      </div>
      <div className="flex gap-2">
        <Button
          type="button"
          variant={activeAccount === "user1" ? "primary" : "secondary"}
          onClick={() => onChange("user1")}
          className="gap-2"
        >
          <User className="h-4 w-4" />
          user1
        </Button>
        <Button
          type="button"
          variant={activeAccount === "admin" ? "primary" : "secondary"}
          onClick={() => onChange("admin")}
          className="gap-2"
        >
          <Shield className="h-4 w-4" />
          admin
        </Button>
      </div>
    </Card>
  );
}
