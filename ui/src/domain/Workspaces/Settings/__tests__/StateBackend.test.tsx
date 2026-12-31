import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { WorkspaceStateBackend } from "../StateBackend";
import axiosInstance from "../../../../config/axiosConfig";

jest.mock("../../../../config/axiosConfig", () => ({
  __esModule: true,
  default: { post: jest.fn() },
  getErrorMessage: (err: any) => err?.message || "Error",
}));

jest.mock("../../Workspaces", () => ({ atomicHeader: {} }));

const workspace = {
  id: "ws-1",
  attributes: { name: "prod-cluster" },
  relationships: { organization: { data: { id: "org-1" } } },
} as any;

describe("WorkspaceStateBackend", () => {
  it("saves the external state backend setting", async () => {
    (axiosInstance.post as jest.Mock).mockResolvedValue({ status: 200 });
    const onWorkspaceUpdate = jest.fn();
    render(
      <WorkspaceStateBackend workspace={workspace} manageWorkspace={true} onWorkspaceUpdate={onWorkspaceUpdate} />
    );

    const checkbox = screen.getByRole("checkbox", { name: /Use the backend declared/ });
    expect(checkbox).not.toBeChecked();
    fireEvent.click(checkbox);
    fireEvent.click(screen.getByRole("button", { name: /save/i }));

    await waitFor(() => expect(onWorkspaceUpdate).toHaveBeenCalled());
    const body = (axiosInstance.post as jest.Mock).mock.calls[0][1];
    expect(body["atomic:operations"][0].href).toBe("/organization/org-1/workspace/ws-1");
    expect(body["atomic:operations"][0].data.attributes).toEqual({ externalStateBackend: true });
  });

  it("shows the current value and is read-only without manage permission", () => {
    const external = { ...workspace, attributes: { ...workspace.attributes, externalStateBackend: true } };
    render(<WorkspaceStateBackend workspace={external} manageWorkspace={false} />);

    const checkbox = screen.getByRole("checkbox", { name: /Use the backend declared/ });
    expect(checkbox).toBeChecked();
    expect(checkbox).toBeDisabled();
  });
});
