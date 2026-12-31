import { Checkbox, Form, Spin, message } from "antd";
import { useState } from "react";
import axiosInstance, { getErrorMessage } from "../../../config/axiosConfig";
import { Workspace } from "../../types";
import { atomicHeader } from "../Workspaces";
import { SettingsPageHeader } from "@/components/settings/SettingsPageHeader";
import { SettingsForm } from "@/components/settings/SettingsForm";

type Props = {
  workspace: Workspace;
  manageWorkspace: boolean;
  onWorkspaceUpdate?: () => void;
};

export const WorkspaceStateBackend = ({ workspace, manageWorkspace, onWorkspaceUpdate }: Props) => {
  const organizationId = workspace.relationships.organization.data.id;
  const [form] = Form.useForm();
  const [saving, setSaving] = useState(false);

  const onFinish = (values: { externalStateBackend: boolean }) => {
    setSaving(true);
    const body = {
      "atomic:operations": [
        {
          op: "update",
          href: `/organization/${organizationId}/workspace/${workspace.id}`,
          data: {
            type: "workspace",
            id: workspace.id,
            attributes: { externalStateBackend: values.externalStateBackend },
          },
        },
      ],
    };
    axiosInstance
      .post("/operations", body, atomicHeader)
      .then((response) => {
        if (response.status === 200) {
          message.success("State backend updated");
          onWorkspaceUpdate?.();
        } else {
          message.error(`Could not update the state backend (HTTP ${response.status})`);
        }
      })
      .catch((error) => message.error(`Could not update the state backend: ${getErrorMessage(error)}`))
      .finally(() => setSaving(false));
  };

  return (
    <div className="generalSettings">
      <SettingsPageHeader
        title="State backend"
        description="By default Terrakube stores this workspace's state and replaces any backend block in its code. Turn this on to keep the state in the backend the code declares."
        divider={false}
      />
      <Spin spinning={saving}>
        <SettingsForm
          form={form}
          name="state-backend"
          onFinish={onFinish}
          initialValues={{ externalStateBackend: workspace.attributes.externalStateBackend ?? false }}
          disabled={!manageWorkspace}
          saveDisabled={!manageWorkspace}
        >
          <Form.Item
            name="externalStateBackend"
            valuePropName="checked"
            label="External state backend"
            extra="Runs read and write the state where the code's backend block points, with the workspace's own credentials. Terrakube keeps a snapshot after each plan, apply or destroy for the States and Resources views. Rollback and sharing this state with other workspaces are not available. Changing this does not move existing state."
          >
            <Checkbox>{"Use the backend declared in this workspace's code"}</Checkbox>
          </Form.Item>
        </SettingsForm>
      </Spin>
    </div>
  );
};
