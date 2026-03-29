# Remote Debugging CineSurfer in Minikube

This guide explains how to enable and use remote debugging for the CineSurfer application when it is deployed to Minikube.

## 1. Enable Debug Mode

To enable debugging, update the Helm values to pass the JDWP (Java Debug Wire Protocol) arguments to the JVM.

1.  Open `k8s/cinesurfer/values-dev.yaml`.
2.  Set `app.debug` to `true`:

    ```yaml
    app:
      debug: true
      image:
        pullPolicy: Never # Use local image
    ```

## 2. Redeploy the Application

Since we only modified Helm templates and values, you can use the `-Upgrade` flag in the deployment script to bypass the Maven and Docker builds for a faster deployment.

Run the following command in PowerShell from the project root:

```powershell
.\deploy-minikube.ps1 -Upgrade
```

*Note: If you made code changes that you want to debug, run `.\deploy-minikube.ps1` without the `-Upgrade` flag.*

## 3. Port Forwarding

Once the application pod is running, you need to forward the debug port (`5005`) from the Kubernetes container to your local machine.

1.  **Find the Pod Name**:
    ```powershell
    kubectl get pods -n cinesurfer -l app=cinesurfer-app
    ```

2.  **Start Port Forwarding**:
    Replace `<POD_NAME>` with the name found from the previous step:
    ```powershell
    kubectl port-forward pod/<POD_NAME> 5005:5005 -n cinesurfer
    ```
    *Keep this terminal window open while debugging.*

## 4. Connect with your IDE (IntelliJ IDEA)

1.  Open the project in IntelliJ IDEA.
2.  Go to **Run -> Edit Configurations...**
3.  Click the **+** (Add New Configuration) and select **Remote JVM Debug**.
4.  Configure the settings:
    *   **Name**: `Remote Debug (Minikube)`
    *   **Host**: `localhost`
    *   **Port**: `5005`
    *   **Use module classpath**: Select the main `cinesurfer` or `CineSurfer` module.
5.  Click **OK**.
6.  Set your breakpoints in the code.
7.  Click the **Debug** button (bug icon) for the new configuration.

You should see a message in the debugger console: `Connected to the target VM...`.
