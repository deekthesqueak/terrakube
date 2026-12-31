package io.terrakube.api.plugin.scheduler.job.tcl.executor;

import io.terrakube.api.plugin.scheduler.job.tcl.executor.ephemeral.EphemeralExecutorService;
import io.terrakube.api.plugin.scheduler.job.tcl.executor.persistent.PersistentExecutorService;
import io.terrakube.api.plugin.scheduler.job.tcl.executor.pull.PullExecutorService;
import io.terrakube.api.plugin.scheduler.job.tcl.model.Flow;
import io.terrakube.api.plugin.scheduler.job.tcl.model.FlowConfig;
import io.terrakube.api.repository.AddressRepository;
import io.terrakube.api.repository.GlobalVarRepository;
import io.terrakube.api.repository.StepRepository;
import io.terrakube.api.repository.VariableRepository;
import io.terrakube.api.rs.Organization;
import io.terrakube.api.rs.agent.Agent;
import io.terrakube.api.rs.job.Job;
import io.terrakube.api.rs.workspace.Workspace;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.Constructor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExternalStateBackendDispatchTest {

    @Mock
    private VariableRepository variableRepository;
    @Mock
    private GlobalVarRepository globalVarRepository;
    @Mock
    private CollectionResolutionService collectionResolutionService;
    @Mock
    private AddressRepository addressRepository;
    @Mock
    private StepRepository stepRepository;
    @Mock
    private PersistentExecutorService persistentExecutorService;
    @Mock
    private EphemeralExecutorService ephemeralExecutorService;
    @InjectMocks
    private ExecutorService executorService;

    @ParameterizedTest
    @CsvSource({
            "terraformPlan, true, terraformPlan:externalState",
            "terraformPlanDestroy, true, terraformPlanDestroy:externalState",
            "terraformApply, true, terraformApply:externalState",
            "terraformDestroy, true, terraformDestroy:externalState",
            "customScripts, true, customScripts",
            "terraformApply, false, terraformApply"})
    void sendsATypeThatOlderExecutorsRefuse(String type, boolean external, String sent) throws Exception {
        Job job = job(external);
        when(variableRepository.findByWorkspace(job.getWorkspace())).thenReturn(Optional.of(List.of()));

        executorService.execute(job, "100", flow(type));

        ArgumentCaptor<ExecutorContext> payload = ArgumentCaptor.forClass(ExecutorContext.class);
        verify(persistentExecutorService).send(eq(job), payload.capture());
        assertThat(payload.getValue().getType()).isEqualTo(sent);
    }

    @Test
    void sendsTheSameTypeToPullRunners() {
        Job job = job(true);
        Agent agent = new Agent();
        agent.setId(UUID.randomUUID());
        agent.setDispatchMode(Agent.DispatchMode.PULL);
        agent.setOrganization(job.getOrganization());
        job.getWorkspace().setInheritAgent(false);
        job.getWorkspace().setAgent(agent);
        PullExecutorService pull = mock(PullExecutorService.class);
        executorService.setPullExecutorService(pull);
        when(pull.available(agent, "100")).thenReturn(true);
        when(variableRepository.findByWorkspace(job.getWorkspace())).thenReturn(Optional.of(List.of()));

        assertThatThrownBy(() -> executorService.execute(job, "100", flow("terraformPlan")))
                .isInstanceOf(DispatchNotClaimedException.class);

        ArgumentCaptor<ExecutorContext> payload = ArgumentCaptor.forClass(ExecutorContext.class);
        verify(pull).send(eq(agent), payload.capture());
        assertThat(payload.getValue().getType()).isEqualTo("terraformPlan:externalState");
    }

    private static Job job(boolean external) {
        Organization organization = new Organization();
        organization.setId(UUID.randomUUID());
        organization.setName("test");
        Workspace workspace = new Workspace();
        workspace.setId(UUID.randomUUID());
        workspace.setName("test");
        workspace.setBranch("main");
        workspace.setSource("https://example.com/test.git");
        workspace.setTerraformVersion("1.9.0");
        workspace.setExternalStateBackend(external);
        Job job = new Job();
        job.setId(42);
        job.setOrganization(organization);
        job.setWorkspace(workspace);
        return job;
    }

    private static Flow flow(String type) {
        FlowConfig config = new Yaml(new Constructor(FlowConfig.class, new LoaderOptions()))
                .load("flow:\n  - type: " + type + "\n    step: 100\n");
        return config.getFlow().get(0);
    }
}
